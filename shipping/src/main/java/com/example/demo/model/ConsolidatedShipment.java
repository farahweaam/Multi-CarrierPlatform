
package com.example.demo.model;

import java.time.Instant;
import java.util.List;

public record ConsolidatedShipment(
        String id,
        String merchantEmail,
        List<String> shipmentIds,
        Instant createdAt,
        double totalWeightKg,
        int parcelCount
) {
    public ConsolidatedShipment {
        shipmentIds = List.copyOf(shipmentIds);

        if (shipmentIds.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two shipments are required for consolidation"
            );
        }

        if (parcelCount != shipmentIds.size()) {
            throw new IllegalArgumentException(
                    "Parcel count must match the number of shipments"
            );
        }
    }
}
