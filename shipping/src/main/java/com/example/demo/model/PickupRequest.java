
package com.example.demo.model;

import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

public class PickupRequest {

    private final String id;
    private final String shipmentId;

    private LocalDate date;
    private String window;

    private final String driverId;
    private final String driverName;

    private PickupStatus status;
    private final Instant createdAt;

    public PickupRequest(
            String shipmentId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this.id = UUID.randomUUID().toString();
        this.shipmentId = shipmentId;
        this.date = date;
        this.window = window;
        this.driverId = driver.getId();
        this.driverName = driver.getName();
        this.status = PickupStatus.SCHEDULED;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getShipmentId() { return shipmentId; }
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
