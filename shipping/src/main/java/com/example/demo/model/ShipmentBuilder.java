
package com.example.demo.model;

import java.util.List;
import java.util.UUID;

import com.example.demo.store.DataStore;

public class ShipmentBuilder {

    private String id;
    private String reference;
    private String merchantEmail;
    private String customerEmail;
    private String senderAddressId;
    private String recipientAddressId;
    private double weightKg;
    private String service;
    private List<String> contents;
    private ParcelDimensions dimensions;
    private double price;
    private double shippingPrice;
    private String carrierName;

    private DataStore store = DataStore.getInstance();

    public ShipmentBuilder id(String id) {
        this.id = id;
        return this;
    }

    public ShipmentBuilder reference(String reference) {
        this.reference = reference;
        return this;
    }

    public ShipmentBuilder merchantEmail(String merchantEmail) {
        this.merchantEmail = merchantEmail;
        return this;
    }

    public ShipmentBuilder customerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
        return this;
    }

    public ShipmentBuilder senderAddressId(String senderAddressId) {
        this.senderAddressId = senderAddressId;
        return this;
    }

    public ShipmentBuilder recipientAddressId(String recipientAddressId) {
        this.recipientAddressId = recipientAddressId;
        return this;
    }

    public ShipmentBuilder weightKg(double weightKg) {
        this.weightKg = weightKg;
        return this;
    }

    public ShipmentBuilder service(String service) {
        this.service = service;
        return this;
    }

    public ShipmentBuilder contents(List<String> contents) {
        this.contents = contents;
        return this;
    }

    public ShipmentBuilder dimensions(ParcelDimensions dimensions) {
        this.dimensions = dimensions;
        return this;
    }

    public ShipmentBuilder price(double price) {
        this.price = price;
        return this;
    }

    public ShipmentBuilder shippingPrice(double shippingPrice) {
        this.shippingPrice = shippingPrice;
        return this;
    }

    public ShipmentBuilder carrierName(String carrierName) {
        this.carrierName = carrierName;
        return this;
    }

    public Shipment build() {

        if (merchantEmail == null || merchantEmail.isBlank()) {
            throw new IllegalArgumentException("Merchant email is required");
        }

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new IllegalArgumentException("Customer email is required");
        }

        if (senderAddressId == null || senderAddressId.isBlank()) {
            throw new IllegalArgumentException("Sender address is required");
        }

        if (recipientAddressId == null || recipientAddressId.isBlank()) {
            throw new IllegalArgumentException("Recipient address is required");
        }

        if (weightKg <= 0 || !Double.isFinite(weightKg)) {
            throw new IllegalArgumentException("Weight must be positive");
        }

        if (service == null ||
                !List.of("STANDARD", "EXPRESS", "OVERNIGHT").contains(service)) {
            throw new IllegalArgumentException("Invalid shipping service");
        }

        if (contents == null || contents.isEmpty() ||
                contents.stream().anyMatch(
                        item -> item == null || item.isBlank())) {
            throw new IllegalArgumentException("Shipment contents are required");
        }

        if (dimensions == null ||
                dimensions.lengthCm() <= 0 ||
                dimensions.widthCm() <= 0 ||
                dimensions.heightCm() <= 0 ||
                !Double.isFinite(dimensions.lengthCm()) ||
                !Double.isFinite(dimensions.widthCm()) ||
                !Double.isFinite(dimensions.heightCm())) {
            throw new IllegalArgumentException(
                    "Valid parcel dimensions are required");
        }

        if (id == null || id.isBlank()) {
            id = store.nextShipmentId();
        }

        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException(
                    "Shipment reference is required");
        }

        if (price <= 0 || !Double.isFinite(price)) {
            throw new IllegalArgumentException("Price must be positive");
        }

        if (carrierName == null || carrierName.isBlank()) {
            {
                throw new IllegalArgumentException(
                        "Carrier name is required");
            }
        }

        return new Shipment(
                id,
                reference,
                merchantEmail,
                customerEmail,
                senderAddressId,
                recipientAddressId,
                weightKg,
                service,
                contents,
                dimensions,
                price,
                carrierName,
                shippingPrice);
    }
}
