
package com.example.demo.model;

import com.example.demo.state.*;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.*;

public class Shipment {

    // Shipment identification
    private final String id;
    private final String reference;

    // Merchant and customer
    private final String merchantEmail;
    private final String customerEmail;

    // Shipment details
    private final String senderAddressId;
    private final String recipientAddressId;
    private final double weightKg;
    private final String service;
    private final List<String> contents;
    private final ParcelDimensions dimensions;
    private final double price;
    private final String carrierName;
    private final double shippingCost;

    // State pattern
    private ShipmentState state = new CreatedState();

    // Tracking history
    private final List<TrackingEvent> history = new ArrayList<>();

    // Original constructor kept for compatibility
    public Shipment(String id, String merchantEmail, String customerEmail, double price) {
        this(
                id,
                null,
                merchantEmail,
                customerEmail,
                null,
                null,
                0.0,
                "STANDARD",
                List.of(),
                null, 
                0.00, 
                null, 
                0.00
        );
    }

    // Full constructor used by Builder
    public Shipment(
            String id,
            String reference,
            String merchantEmail,
            String customerEmail,
            String senderAddressId,
            String recipientAddressId,
            double weightKg,
            String service,
            List<String> contents,
            ParcelDimensions dimensions, 
            double price, 
            String carrierName,
            double shippingCost
    ) {
        this.id = id;
        this.reference = reference;
        this.merchantEmail = merchantEmail;
        this.customerEmail = customerEmail;
        this.senderAddressId = senderAddressId;
        this.recipientAddressId = recipientAddressId;
        this.weightKg = weightKg;
        this.service = service;
        this.contents = List.copyOf(contents);
        this.dimensions = dimensions;
        this.price = price;
        this.carrierName = carrierName;
        this.shippingCost=shippingCost;

        history.add(new TrackingEvent(
                ShipmentStatus.CREATED,
                Instant.now(),
                "Shipment created"
        ));
    }

    @JsonProperty
    public String id() {
        return id;
    }

    @JsonProperty
    public String reference() {
        return reference;
    }

    @JsonProperty
    public String merchantEmail() {
        return merchantEmail;
    }

    @JsonProperty
    public String customerEmail() {
        return customerEmail;
    }

    @JsonProperty
    public String senderAddressId() {
        return senderAddressId;
    }

    @JsonProperty
    public String recipientAddressId() {
        return recipientAddressId;
    }

    @JsonProperty
    public double weightKg() {
        return weightKg;
    }

    @JsonProperty
    public String service() {
        return service;
    }

    @JsonProperty
    public List<String> contents() {
        return contents;
    }

    @JsonProperty
    public ParcelDimensions dimensions() {
        return dimensions;
    }

    @JsonProperty
    public synchronized ShipmentStatus status() {
        return state.status();
    }

    @JsonProperty
    public synchronized List<TrackingEvent> history() {
        return List.copyOf(history);
    }

    @JsonProperty
    public synchronized double price(){
        return this.price;
    }

    @JsonProperty 
    public synchronized double shippingCost(){
        return this.shippingCost;
    }

    @JsonProperty
    public synchronized String carrierName()
    {
        return this.carrierName;
    }

    // State pattern behavior
    public synchronized void apply(ShipmentStatus next, String note) {
        state = switch (next) {
            case PICKED_UP -> state.pickUp();
            case IN_TRANSIT -> state.transit();
            case OUT_FOR_DELIVERY -> state.outForDelivery();
            case DELIVERED -> state.deliver();
            case EXCEPTION -> state.fail();
            case CREATED ->
                    throw new IllegalStateException("Shipment already exists");
        };

        history.add(new TrackingEvent(next, Instant.now(), note));
    }
}
