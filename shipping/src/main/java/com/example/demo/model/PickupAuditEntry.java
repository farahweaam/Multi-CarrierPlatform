
package com.example.demo.model;

import java.time.Instant;

public record PickupAuditEntry(
        String id,
        String pickupId,
        String shipmentId,
        String operation,
        String performedBy,
        Instant timestamp,
        String details
) {}
