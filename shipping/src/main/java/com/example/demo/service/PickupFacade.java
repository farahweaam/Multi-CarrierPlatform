
package com.example.demo.service;

import com.example.demo.command.*;
import com.example.demo.model.*;
import com.example.demo.store.DataStore;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class PickupFacade {

    private final DataStore store= DataStore.getInstance();
    private final PickupCommandInvoker invoker;

    public PickupFacade() {
        this.invoker = new PickupCommandInvoker();
    }


    public synchronized PickupRequest schedulePickup(
            String shipmentId,
            LocalDate date,
            String window,
            String performedBy
    ) {
        Shipment shipment = findShipment(shipmentId);

        // A member of a consolidation cannot be picked up individually.
        boolean belongsToConsolidation =
                store.consolidations.values().stream()
                        .anyMatch(group ->
                                group.shipmentIds().contains(shipmentId));

        if (belongsToConsolidation) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This shipment belongs to a consolidation group. " +
                            "Please schedule pickup for the entire group."
            );
        }

        if (shipment.status() != ShipmentStatus.CREATED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only CREATED shipments can be scheduled for pickup."
            );
        }

        validateShipment(shipment);

        return createPickup(
                List.of(shipmentId),
                null,
                date,
                window,
                performedBy
        );
    }

    public synchronized PickupRequest scheduleConsolidatedPickup(
            String consolidationId,
            LocalDate date,
            String window,
            String performedBy
    ) {
        ConsolidatedShipment group =
                store.consolidations.get(consolidationId);

        if (group == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consolidation group not found."
            );
        }

        List<Shipment> shipments = group.shipmentIds().stream()
                .map(this::findShipment)
                .toList();

        for (Shipment shipment : shipments) {
            if (shipment.status() != ShipmentStatus.CREATED) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "All shipments in the group must have CREATED status."
                );
            }

            validateShipment(shipment);
        }

        return createPickup(
                group.shipmentIds(),
                group.id(),
                date,
                window,
                performedBy
        );
    }

    private PickupRequest createPickup(
            List<String> shipmentIds,
            String consolidationId,
            LocalDate date,
            String window,
            String performedBy
    ) {
        boolean alreadyActive = store.pickupRequests.values().stream()
                .anyMatch(p -> isActive(p) &&
                        p.getShipmentIds().stream().anyMatch(shipmentIds::contains));

        if (alreadyActive) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "One or more shipments already have an active pickup."
            );
        }

        validateDateAndWindow(date, window);

        Driver assignedDriver = null;

        List<Driver> availableDrivers = store.drivers.values().stream()
                .sorted(Comparator.comparing(Driver::getId))
                .toList();

        for (Driver driver : availableDrivers) {

            if (hasScheduleConflict(driver, date, window)) {
                continue;
            }

            if (driver.assign()) {
                assignedDriver = driver;
                break;
            }
        }

        if (assignedDriver == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No drivers available for this date and time window."
            );
        }

        try {
            SchedulePickupCommand command = new SchedulePickupCommand(
                    shipmentIds,
                    consolidationId,
                    date,
                    window,
                    assignedDriver
            );

            invoker.executeCommand(command);

            PickupRequest pickup = command.getResult();

            String description = consolidationId == null
                    ? "Individual pickup scheduled."
                    : "Consolidated pickup scheduled for group " +
                    consolidationId + " covering " +
                    shipmentIds.size() + " shipments.";

            recordAudit(
                    pickup,
                    "SCHEDULE",
                    performedBy,
                    description + " Driver: " + assignedDriver.getName()
            );

            assignedDriver.release();
            return pickup;


        } catch (RuntimeException e) {
            assignedDriver.release();
            throw e;
        }
    }

    public List<PickupRequest> getDriverPickups(String driverId) {

        return store.pickupRequests.values().stream()
                .filter(p -> p.getDriverId().equals(driverId))
                .sorted(Comparator.comparing(PickupRequest::getDate))
                .toList();
    }
    public synchronized PickupRequest completeDriverPickup(
            String pickupId,
            String driverId,
            String performedBy
    ) {
        PickupRequest pickup = findPickup(pickupId);

        if (!pickup.getDriverId().equals(driverId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only complete pickups assigned to you."
            );
        }

        return completePickup(pickupId, performedBy);
    }
    public String getDriverIdForEmail(String email) {
        return store.driverAccounts.get(email);
    }
    public synchronized PickupRequest confirmPickup(
            String pickupId,
            String performedBy
    ) {
        PickupRequest pickup = findPickup(pickupId);

        if (pickup.getStatus() != PickupStatus.SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only scheduled pickups can be confirmed."
            );
        }

        ConfirmPickupCommand command =
                new ConfirmPickupCommand(pickup);

        invoker.executeCommand(command);

        recordAudit(
                pickup,
                "CONFIRM",
                performedBy,
                "Pickup confirmed. Driver: " + pickup.getDriverName()
        );

        return pickup;
    }

    public synchronized PickupRequest reschedulePickup(
            String pickupId,
            LocalDate date,
            String window,
            String performedBy
    ) {
        PickupRequest pickup = findPickup(pickupId);

        ensureActive(pickup);
        validateDateAndWindow(date, window);

        LocalDate oldDate = pickup.getDate();
        String oldWindow = pickup.getWindow();

        ReschedulePickupCommand command =
                new ReschedulePickupCommand(pickup, date, window);

        invoker.executeCommand(command);

        recordAudit(
                pickup,
                "RESCHEDULE",
                performedBy,
                "Changed from " + oldDate + " (" + oldWindow +
                        ") to " + date + " (" + window + ")"
        );

        return pickup;
    }

    public synchronized PickupRequest cancelPickup(
            String pickupId,
            String performedBy
    ) {
        PickupRequest pickup = findPickup(pickupId);
        ensureActive(pickup);

        Driver driver = findDriver(pickup.getDriverId());

        CancelPickupCommand command =
                new CancelPickupCommand(pickup, driver);

        invoker.executeCommand(command);

        recordAudit(
                pickup,
                "CANCEL",
                performedBy,
                "Pickup cancelled. Driver released: " + driver.getName()
        );

        return pickup;
    }


    public synchronized PickupRequest completePickup(
            String pickupId,
            String performedBy
    ) {
        PickupRequest pickup = findPickup(pickupId);

        if (pickup.getStatus() != PickupStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Confirm the pickup before completing it."
            );
        }

        List<Shipment> shipments = pickup.getShipmentIds().stream()
                .map(this::findShipment)
                .toList();

        Driver driver = findDriver(pickup.getDriverId());

        CompletePickupCommand command =
                new CompletePickupCommand(pickup, shipments, driver);

        invoker.executeCommand(command);

        recordAudit(
                pickup,
                "COMPLETE",
                performedBy,
                "Pickup completed by " + driver.getName() +
                        ". Number of shipments collected: " +
                        shipments.size()
        );

        return pickup;
    }


    public List<PickupRequest> getAllPickups() {
        return store.pickupRequests.values().stream().toList();
    }

    public PickupRequest getPickup(String pickupId) {
        return findPickup(pickupId);
    }

    public List<PickupAuditEntry> getPickupHistory(String pickupId) {
        findPickup(pickupId);

        return store.pickupAuditHistory.stream()
                .filter(entry -> entry.pickupId().equals(pickupId))
                .sorted(Comparator.comparing(PickupAuditEntry::timestamp))
                .toList();
    }



    private void validateShipment(Shipment shipment) {

        // 1. Validate sender address
        Address sender = store.addresses.get(shipment.senderAddressId());

        if (sender == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sender address does not exist."
            );
        }

        if (!shipment.merchantEmail().equals(sender.ownerEmail()) ||
                !"SENDER".equals(sender.type())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sender address or ownership."
            );
        }

        // 2. Validate recipient address
        // 2. Validate recipient address
        Address recipient = store.addresses.get(shipment.recipientAddressId());

        if (recipient == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recipient address does not exist."
            );
        }

        if (!shipment.customerEmail().equals(recipient.ownerEmail()) ||
                !"RECIPIENT".equals(recipient.type())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid recipient address or ownership."
            );
        }

        // 3. Validate weight
        double weight = shipment.weightKg();

        if (!Double.isFinite(weight) || weight <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipment weight must be greater than zero."
            );
        }

        if (weight > 30) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipment weight cannot exceed 30 kg per parcel."
            );
        }

        // 4. Validate dimensions exist
        ParcelDimensions dimensions = shipment.dimensions();

        if (dimensions == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipment dimensions are required."
            );
        }

        double length = dimensions.lengthCm();
        double width = dimensions.widthCm();
        double height = dimensions.heightCm();

        // 5. Validate all dimensions are positive and finite
        if (!Double.isFinite(length) || length <= 0 ||
                !Double.isFinite(width) || width <= 0 ||
                !Double.isFinite(height) || height <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All parcel dimensions must be greater than zero."
            );
        }

        // 6. Validate maximum dimension
        if (length > 150 || width > 150 || height > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No parcel dimension can exceed 150 cm."
            );
        }
    }



    private boolean isActive(PickupRequest pickup) {
        return pickup.getStatus() == PickupStatus.SCHEDULED ||
                pickup.getStatus() == PickupStatus.CONFIRMED;
    }

    private void ensureActive(PickupRequest pickup) {
        if (!isActive(pickup)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This pickup is no longer active."
            );
        }
    }

    private void recordAudit(
            PickupRequest pickup,
            String operation,
            String performedBy,
            String details
    ) {
        PickupAuditEntry entry = new PickupAuditEntry(
                UUID.randomUUID().toString(),
                pickup.getId(),
                pickup.getShipmentId(),
                operation,
                performedBy,
                Instant.now(),
                details
        );

        store.pickupAuditHistory.add(entry);
    }

    private Shipment findShipment(String shipmentId) {
        return store.shipments.stream()
                .filter(s -> s.id().equals(shipmentId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Shipment not found."
                ));
    }

    private PickupRequest findPickup(String pickupId) {
        PickupRequest pickup = store.pickupRequests.get(pickupId);

        if (pickup == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pickup request not found."
            );
        }

        return pickup;
    }

    private Driver findDriver(String driverId) {
        Driver driver = store.drivers.get(driverId);

        if (driver == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Driver not found."
            );
        }

        return driver;
    }

    private void validateDateAndWindow(LocalDate date, String window) {
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pickup date cannot be in the past."
            );
        }

        if (window == null ||
                !List.of("MORNING", "AFTERNOON", "EVENING").contains(window)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pickup time window."
            );
        }
    }
    private boolean hasScheduleConflict(
            Driver driver,
            LocalDate date,
            String window
    ) {
        return store.pickupRequests.values().stream()
                .anyMatch(p ->
                        p.getDriverId().equals(driver.getId()) &&
                                p.getDate().equals(date) &&
                                p.getWindow().equals(window) &&
                                isActive(p)
                );
    }
    public List<PickupAuditEntry> getShipmentHistory(String shipmentId) {

        // Make sure the shipment exists.
        findShipment(shipmentId);

        // Find every pickup that includes this shipment.
        java.util.Set<String> relatedPickupIds =
                store.pickupRequests.values().stream()
                        .filter(p -> p.getShipmentIds().contains(shipmentId))
                        .map(PickupRequest::getId)
                        .collect(java.util.stream.Collectors.toSet());

        // Collect audit events from all those pickups.
        return store.pickupAuditHistory.stream()
                .filter(entry -> relatedPickupIds.contains(entry.pickupId()))
                .sorted(Comparator.comparing(PickupAuditEntry::timestamp))
                .toList();
    }
    public void ensureShipmentBelongsToMerchant(
            String shipmentId, String merchantEmail) {

        Shipment shipment = findShipment(shipmentId);

        if (!shipment.merchantEmail().equalsIgnoreCase(merchantEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only schedule pickups for your own shipments."
            );
        }
    }

    public void ensureConsolidationBelongsToMerchant(
            String consolidationId, String merchantEmail) {

        ConsolidatedShipment group = store.consolidations.get(consolidationId);

        if (group == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Consolidation group not found."
            );
        }

        boolean ownsAllShipments = group.shipmentIds().stream()
                .map(this::findShipment)
                .allMatch(s -> s.merchantEmail().equalsIgnoreCase(merchantEmail));

        if (!ownsAllShipments) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only schedule your own consolidation groups."
            );
        }
    }

    public void ensurePickupBelongsToMerchant(
            String pickupId, String merchantEmail) {

        PickupRequest pickup = findPickup(pickupId);

        boolean ownsAllShipments = pickup.getShipmentIds().stream()
                .map(this::findShipment)
                .allMatch(s -> s.merchantEmail().equalsIgnoreCase(merchantEmail));

        if (!ownsAllShipments) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only manage your own pickups."
            );
        }
    }

    public List<PickupRequest> getMerchantPickups(String merchantEmail) {

        return store.pickupRequests.values().stream()
                .filter(p -> p.getShipmentIds().stream()
                        .allMatch(id -> {
                            Shipment shipment = findShipment(id);
                            return shipment.merchantEmail()
                                    .equalsIgnoreCase(merchantEmail);
                        }))
                .toList();
    }
}
