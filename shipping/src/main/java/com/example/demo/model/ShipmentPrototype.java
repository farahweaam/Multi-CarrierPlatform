
package com.example.demo.model;

import java.util.List;

import com.example.demo.store.DataStore;

public class ShipmentPrototype {

    private final Shipment original;

    public ShipmentPrototype(Shipment original) {
        if (original == null) {
            throw new IllegalArgumentException(
                    "Original shipment cannot be null");
        }

        this.original = original;
    }

    public ShipmentDraft cloneDraft() {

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
                            "service, and dimensions.");
        }

        return new ShipmentDraft(
                original.customerEmail(),
                original.senderAddressId(),
                original.recipientAddressId(),
                original.weightKg(),
                original.service(),
                List.copyOf(original.contents()), // copy, not shared with the original
                original.dimensions());
    }
}
