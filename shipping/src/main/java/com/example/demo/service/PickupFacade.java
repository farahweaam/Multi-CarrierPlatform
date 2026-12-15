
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

    private final DataStore store;
    private final PickupCommandInvoker invoker;

    public PickupFacade(DataStore store) {
        this.store = store;
        this.invoker = new PickupCommandInvoker();
    }

    public synchronized PickupRequest schedulePickup(
            String shipmentId,
            LocalDate date,
            String window,
            String performedBy
    ) {
        Shipment shipment = findShipment(shipmentId);

        if (shipment.status() != ShipmentStatus.CREATED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only CREATED shipments can be scheduled for pickup."
            );
        }

        validateShipment(shipment);

        boolean alreadyActive = store.pickupRequests.values().stream()
                .anyMatch(p -> p.getShipmentId().equals(shipmentId)
                        && isActive(p));

        if (alreadyActive) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This shipment already has an active pickup."
            );
        }

        validateDateAndWindow(date, window);

        List<Driver> availableDrivers = store.drivers.values().stream()
                .filter(Driver::isAvailable)
                .sorted(Comparator.comparing(Driver::getId))
                .toList();

        Driver assignedDriver = null;

        for (Driver driver : availableDrivers) {
            if (driver.assign()) {
                assignedDriver = driver;
                break;
            }
        }

        if (assignedDriver == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No available drivers. Driver capacity is full."
            );
        }

        try {
            SchedulePickupCommand command = new SchedulePickupCommand(
                    store,
                    shipmentId,
                    date,
                    window,
                    assignedDriver
            );

            invoker.executeCommand(command);

            PickupRequest pickup = command.getResult();

            recordAudit(
                    pickup,
                    "SCHEDULE",
                    performedBy,
                    "Pickup scheduled for " + date +
                            " during " + window +
                            ". Driver: " + assignedDriver.getName()
            );

            return pickup;

        } catch (RuntimeException e) {
            assignedDriver.release();
            throw e;
        }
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

        Shipment shipment = findShipment(pickup.getShipmentId());
        Driver driver = findDriver(pickup.getDriverId());

        CompletePickupCommand command =
                new CompletePickupCommand(pickup, shipment, driver);

        invoker.executeCommand(command);

        recordAudit(
                pickup,
                "COMPLETE",
                performedBy,
                "Shipment collected by " + driver.getName()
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

        Address sender = store.addresses.get(shipment.senderAddressId());
        Address recipient = store.addresses.get(shipment.recipientAddressId());

        System.out.println("===== PICKUP VALIDATION =====");
        System.out.println("Shipment: " + shipment.id());
        System.out.println("Sender address ID: " + shipment.senderAddressId());
        System.out.println("Recipient address ID: " + shipment.recipientAddressId());
        System.out.println("Merchant email: " + shipment.merchantEmail());
        System.out.println("Customer email: " + shipment.customerEmail());

        System.out.println("Sender found: " + (sender != null));
        System.out.println("Recipient found: " + (recipient != null));

        if (sender != null) {
            System.out.println("Sender type: " + sender.type());
            System.out.println("Sender owner: " + sender.ownerEmail());
        }

        if (recipient != null) {
            System.out.println("Recipient type: " + recipient.type());
            System.out.println("Recipient owner: " + recipient.ownerEmail());
        }

        System.out.println("Weight: " + shipment.weightKg());
        System.out.println("Dimensions: " + shipment.dimensions());

        // Existing validation continues below...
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
}
