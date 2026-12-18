
package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.permission.*;
import com.example.demo.service.AuthService;
import com.example.demo.service.ConsolidationService;
import com.example.demo.store.DataStore;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

        // Request received from the frontend
        record ShipmentRequest(
                        String customerEmail,
                        String senderAddressId,
                        String recipientAddressId,
                        double weightKg,
                        String service,
                        List<String> contents,
                        ParcelDimensions dimensions,
                        double price,
                        String carrierName,
                        double shippingPrice) {
        }

        record ConsolidationRequest(List<String> shipmentIds) {
        }

        record CourierRequest(String courierName) {
        }

        private final AuthService auth;
        private final PermissionService permissions;
        private final DataStore store = DataStore.getInstance();
        private final ConsolidationService consolidationService;

        public ShipmentController(
                        AuthService auth,
                        PermissionService permissions,
                        ConsolidationService consolidationService) {
                this.auth = auth;
                this.permissions = permissions;
                this.consolidationService = consolidationService;
        }

        // Existing endpoint: view shipments
        @GetMapping
        public List<Shipment> visible(
                        @RequestHeader("X-Token") String token) {
                User user = auth.currentUser(token);
                PermissionStrategy strategy = permissions.forUser(user);

                return store.shipments.stream()
                                .filter(s -> strategy.canViewShipment(user, s))
                                .toList();
        }

        // Existing endpoint: available actions
        @GetMapping("/actions")
        public Map<String, Boolean> actions(
                        @RequestHeader("X-Token") String token) {
                PermissionStrategy strategy = permissions.forUser(auth.currentUser(token));

                return Map.of(
                                "createShipment", strategy.canCreateShipment(),
                                "schedulePickup", strategy.canSchedulePickup());
        }

        // Builder Pattern: create a shipment
        @PostMapping
        public Shipment create(
                        @RequestHeader("X-Token") String token,
                        @RequestBody ShipmentRequest request) {
                User user = auth.currentUser(token);
                PermissionStrategy strategy = permissions.forUser(user);

                if (!strategy.canCreateShipment()) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }

                if (request == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Shipment details are required");
                }

                if (request.customerEmail() == null || request.customerEmail().isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Customer email is required");
                }
                String customerEmail = request.customerEmail().trim();

                // Validate sender address
                Address sender = store.addresses.get(request.senderAddressId());

                if (sender == null
                                || !"SENDER".equals(sender.type())
                                || (user.role() != Role.ADMIN
                                                && !sender.ownerEmail().equalsIgnoreCase(user.email()))) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Invalid sender address");
                }

                // Validate recipient address (customer needs no account)
                Address recipient = store.addresses.get(request.recipientAddressId());

                if (recipient == null
                                || !"RECIPIENT".equals(recipient.type())
                                || !recipient.ownerEmail().equalsIgnoreCase(customerEmail)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "The recipient address must belong to the selected customer.");
                }

                try {
                        Shipment shipment = new ShipmentBuilder()
                                        .reference(store.nextShipmentReference())
                                        .merchantEmail(user.role() == Role.ADMIN ? sender.ownerEmail() : user.email())
                                        .customerEmail(customerEmail)
                                        .senderAddressId(request.senderAddressId())
                                        .recipientAddressId(request.recipientAddressId())
                                        .weightKg(request.weightKg())
                                        .service(request.service())
                                        .contents(request.contents())
                                        .dimensions(request.dimensions())
                                        .price(request.price())
                                        .carrierName(request.carrierName())
                                        .shippingPrice(request.shippingPrice())
                                        .build();

                        store.shipments.add(shipment);
                        return shipment;

                } catch (IllegalArgumentException e) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, e.getMessage());
                }
        }

        // Prototype Pattern: clone an existing shipment

        @PostMapping("/{id}/clone")
        public ShipmentDraft cloneShipment(
                        @RequestHeader("X-Token") String token,
                        @PathVariable String id) {

                User user = auth.currentUser(token);
                PermissionStrategy strategy = permissions.forUser(user);

                if (!strategy.canCreateShipment()) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }

                Shipment original = store.shipments.stream()
                                .filter(s -> s.id().equals(id))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Shipment not found"));

                if (!strategy.canViewShipment(user, original)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }

                // The addresses may have been deleted since the original was created
                if (!store.addresses.containsKey(original.senderAddressId())
                                || !store.addresses.containsKey(original.recipientAddressId())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "One of this shipment's addresses no longer exists, "
                                                        + "so it can't be cloned.");
                }

                try {
                        return new ShipmentPrototype(original).cloneDraft();
                } catch (IllegalArgumentException e) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
                }
        }

        // Consolidation: group related shipments
        @PostMapping("/consolidate")
        public ConsolidatedShipment consolidate(
                        @RequestHeader("X-Token") String token,
                        @RequestBody ConsolidationRequest request) {
                User user = auth.currentUser(token);

                if (request == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Shipment IDs are required");
                }

                return consolidationService.consolidate(
                                user,
                                request.shipmentIds());
        }

        // View consolidated shipments
        @GetMapping("/consolidations")
        public List<ConsolidatedShipment> visibleConsolidations(
                        @RequestHeader("X-Token") String token) {
                User user = auth.currentUser(token);

                if (user.role() != Role.ADMIN &&
                                user.role() != Role.MERCHANT &&
                                user.role() != Role.DISPATCHER) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "You are not allowed to view consolidation groups.");
                }

                return store.consolidations.values().stream()
                                .filter(c -> user.role() == Role.ADMIN ||
                                                c.merchantEmail().equals(user.email()) ||
                                                user.role() == Role.DISPATCHER)
                                .toList();
        }

        // Generate and save a shipment label
        @PostMapping("/{id}/label")
        public ShipmentLabel generateLabel(
                        @RequestHeader("X-Token") String token,
                        @PathVariable String id) {
                User user = auth.currentUser(token);

                Shipment shipment = store.shipments.stream()
                                .filter(s -> s.id().equals(id))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Shipment not found"));

                PermissionStrategy strategy = permissions.forUser(user);

                if (!strategy.canViewShipment(user, shipment)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }

                Address sender = store.addresses.get(shipment.senderAddressId());
                Address recipient = store.addresses.get(shipment.recipientAddressId());

                if (sender == null || recipient == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Shipment addresses could not be found");
                }

                ShipmentLabel label = new ShipmentLabel(
                                "LBL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                                shipment.id(),
                                shipment.reference(),
                                sender.name() + ", " + sender.street() + ", " + sender.city(),
                                recipient.name() + ", " + recipient.street() + ", " + recipient.city(),
                                shipment.weightKg(),
                                shipment.service(),
                                shipment.contents(),
                                shipment.dimensions(),
                                java.time.Instant.now(),
                                shipment.carrierName());

                store.shipmentLabels.put(shipment.id(), label);

                return label;
        }

        // Reserve a courier for a shipment
        @PostMapping("/{id}/courier")
        public CourierReservation reserveCourier(
                        @RequestHeader("X-Token") String token,
                        @PathVariable String id,
                        @RequestBody CourierRequest request) {
                User user = auth.currentUser(token);

                Shipment shipment = store.shipments.stream()
                                .filter(s -> s.id().equals(id))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Shipment not found"));

                PermissionStrategy strategy = permissions.forUser(user);

                if (!strategy.canViewShipment(user, shipment)
                                || !strategy.canCreateShipment()) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }

                if (request == null || request.courierName() == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Courier name is required");
                }

                String courier = request.courierName().trim().toUpperCase();

                if (!List.of("FASTSHIP", "NILEEXPRESS").contains(courier)) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST, "Unsupported courier");
                }

                CourierReservation existing = store.courierReservations.get(shipment.id());

                if (existing != null) {
                        return existing;
                }

                CourierReservation reservation = new CourierReservation(
                                "CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                                shipment.id(),
                                shipment.reference(),
                                courier,
                                "RESERVED",
                                java.time.Instant.now());

                store.courierReservations.put(shipment.id(), reservation);

                return reservation;
        }

        @GetMapping("/couriers")
        public Map<String, CourierReservation> visibleCourierReservations(
                        @RequestHeader("X-Token") String token) {
                User user = auth.currentUser(token);
                PermissionStrategy strategy = permissions.forUser(user);

                return store.courierReservations.entrySet().stream()
                                .filter(entry -> store.shipments.stream().anyMatch(
                                                shipment -> shipment.id().equals(entry.getKey())
                                                                && strategy.canViewShipment(user, shipment)))
                                .collect(java.util.stream.Collectors.toMap(
                                                Map.Entry::getKey,
                                                Map.Entry::getValue));
        }
}
