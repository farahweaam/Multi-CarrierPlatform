
package com.example.demo.model;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class PickupRequest {

    private final String id;
    private final String shipmentId;
    private final List<String> shipmentIds;
    private final String consolidationId;

    private LocalDate date;
    private String window;

    private final String driverId;
    private final String driverName;

    private PickupStatus status;
    private final Instant createdAt;

    // Existing individual pickup constructor
    public PickupRequest(
            String shipmentId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this(List.of(shipmentId), null, date, window, driver);
    }

    // Supports both individual and consolidated pickups
    public PickupRequest(
            List<String> shipmentIds,
            String consolidationId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        if (shipmentIds == null || shipmentIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one shipment is required."
            );
        }

        this.id = UUID.randomUUID().toString();
        this.shipmentIds = List.copyOf(shipmentIds);
        this.shipmentId = this.shipmentIds.get(0);
        this.consolidationId = consolidationId;

        this.date = date;
        this.window = window;

        this.driverId = driver.getId();
        this.driverName = driver.getName();

        this.status = PickupStatus.SCHEDULED;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getShipmentId() { return shipmentId; }
    public List<String> getShipmentIds() { return shipmentIds; }
    public String getConsolidationId() { return consolidationId; }
    public boolean isConsolidated() { return consolidationId != null; }

    public LocalDate getDate() { return date; }
    public String getWindow() { return window; }

    public String getDriverId() { return driverId; }
    public String getDriverName() { return driverName; }

    public PickupStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void reschedule(LocalDate date, String window) {
        if (status != PickupStatus.SCHEDULED &&
                status != PickupStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only active pickups can be rescheduled."
            );
        }

        this.date = date;
        this.window = window;
    }

    public void confirm() {
        if (status != PickupStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled pickups can be confirmed."
            );
        }

        this.status = PickupStatus.CONFIRMED;
    }

    public void cancel() {
        if (status != PickupStatus.SCHEDULED &&
                status != PickupStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only active pickups can be cancelled."
            );
        }

        this.status = PickupStatus.CANCELLED;
    }

    public void complete() {
        if (status != PickupStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed pickups can be completed."
            );
        }

        this.status = PickupStatus.COMPLETED;
    }
}
