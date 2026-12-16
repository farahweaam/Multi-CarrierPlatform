
package com.example.demo.model;

import java.time.Instant;
import java.util.List;

public record ShipmentLabel(
                String labelNumber,
                String shipmentId,
                String shipmentReference,
                String sender,
                String recipient,
                double weightKg,
                String service,
                List<String> contents,
                ParcelDimensions dimensions,
                Instant generatedAt,
                String carrierName) {
}
