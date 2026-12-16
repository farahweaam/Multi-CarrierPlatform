
package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class ConsolidationService {

    private final DataStore store;

    public ConsolidationService(DataStore store) {
        this.store = store;
    }

    public synchronized ConsolidatedShipment consolidate(
            User user,
            List<String> shipmentIds
    ) {
        if (user.role() != Role.MERCHANT &&
                user.role() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (shipmentIds == null ||
                shipmentIds.size() < 2 ||
                shipmentIds.stream().anyMatch(
                        id -> id == null || id.isBlank()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select at least two valid shipments"
            );
        }

        if (new HashSet<>(shipmentIds).size() != shipmentIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate shipment IDs are not allowed"
            );
        }

        // Prevent shipments from being consolidated more than once.
        Set<String> alreadyConsolidated = new HashSet<>();

        for (ConsolidatedShipment group : store.consolidations.values()) {
            alreadyConsolidated.addAll(group.shipmentIds());
        }

        for (String id : shipmentIds) {
            if (alreadyConsolidated.contains(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Shipment already belongs to a consolidation: " + id
                );
            }
        }

        List<Shipment> selected = shipmentIds.stream()
                .map(id -> store.shipments.stream()
                        .filter(s -> s.id().equals(id))
                        .findFirst()
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Shipment not found: " + id
                        )))
                .toList();

        Shipment first = selected.get(0);
        // Prevent consolidating shipments that already have active pickups.
        boolean hasActivePickup = store.pickupRequests.values().stream()
                .anyMatch(pickup ->
                        (pickup.getStatus() == PickupStatus.SCHEDULED ||
                                pickup.getStatus() == PickupStatus.CONFIRMED) &&
                                pickup.getShipmentIds().stream().anyMatch(shipmentIds::contains)
                );

        if (hasActivePickup) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A shipment with an active pickup cannot be consolidated."
            );
        }

        for (Shipment shipment : selected) {

            if (user.role() == Role.MERCHANT &&
                    !shipment.merchantEmail().equals(user.email())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only consolidate your own shipments"
                );
            }

            if (!shipment.merchantEmail().equals(first.merchantEmail())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Shipments must belong to the same merchant"
                );
            }

            if (shipment.status() != ShipmentStatus.CREATED) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only CREATED shipments can be consolidated"
                );
            }

            if (shipment.senderAddressId() == null ||
                    shipment.recipientAddressId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Shipments must have valid addresses"
                );
            }

            if (!Objects.equals(
                    shipment.senderAddressId(),
                    first.senderAddressId()
            ) || !Objects.equals(
                    shipment.recipientAddressId(),
                    first.recipientAddressId()
            )) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Shipments must have the same sender and recipient"
                );
            }
        }

        double totalWeightKg = selected.stream()
                .mapToDouble(Shipment::weightKg)
                .sum();

        ConsolidatedShipment consolidated = new ConsolidatedShipment(
                UUID.randomUUID().toString(),
                first.merchantEmail(),
                shipmentIds,
                Instant.now(),
                totalWeightKg,
                selected.size()
        );

        store.consolidations.put(consolidated.id(), consolidated);

        return consolidated;
    }
}
