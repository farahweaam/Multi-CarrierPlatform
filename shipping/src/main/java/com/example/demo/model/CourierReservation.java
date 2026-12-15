
package com.example.demo.model;

import java.time.Instant;

public record CourierReservation(
        String reservationId,
        String shipmentId,
        String shipmentReference,
        String courierName,
        String status,
        Instant reservedAt
) {}
