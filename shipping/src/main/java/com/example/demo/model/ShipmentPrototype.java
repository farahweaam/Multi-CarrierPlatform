
package com.example.demo.model;

public class ShipmentPrototype {

    private final Shipment original;

    public ShipmentPrototype(Shipment original) {
        if (original == null) {
            throw new IllegalArgumentException(
                    "Original shipment cannot be null"
            );
        }

        this.original = original;
    }

    public Shipment cloneShipment(String newReference) {

        if (original.senderAddressId() == null ||
                original.recipientAddressId() == null ||
                original.contents() == null ||
                original.contents().isEmpty() ||
                original.dimensions() == null ||
                original.weightKg() <= 0 ||
                original.service() == null ||
                original.service().isBlank()) {

            throw new IllegalArgumentException(
                    "This shipment is incomplete and cannot be cloned. " +
                            "It must have valid addresses, contents, weight, " +
                            "service, and dimensions."
            );
        }

        return new ShipmentBuilder()
                .reference(newReference)
                .merchantEmail(original.merchantEmail())
                .customerEmail(original.customerEmail())
                .senderAddressId(original.senderAddressId())
                .recipientAddressId(original.recipientAddressId())
                .weightKg(original.weightKg())
                .service(original.service())
                .contents(original.contents())
                .dimensions(original.dimensions())
                .build();
    }
}
