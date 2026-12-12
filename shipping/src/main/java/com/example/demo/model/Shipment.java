package com.example.demo.model;

import com.example.demo.state.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.*;

public class Shipment {
    private final String id;
    private final String merchantEmail;
    private final String customerEmail;
    private ShipmentState state = new CreatedState();
    private final List<TrackingEvent> history = new ArrayList<>();

    public Shipment(String id, String merchantEmail, String customerEmail) {
        this.id = id;
        this.merchantEmail = merchantEmail;
        this.customerEmail = customerEmail;
        history.add(new TrackingEvent(ShipmentStatus.CREATED, Instant.now(), "Shipment created"));
    }

  
    @JsonProperty public String id() { return id; }
    @JsonProperty public String merchantEmail() { return merchantEmail; }
    @JsonProperty public String customerEmail() { return customerEmail; }
    @JsonProperty public synchronized ShipmentStatus status() { return state.status(); }
    @JsonProperty public synchronized List<TrackingEvent> history() { return List.copyOf(history); }

   
    public synchronized void apply(ShipmentStatus next, String note) {
        state = switch (next) {
            case PICKED_UP -> state.pickUp();
            case IN_TRANSIT -> state.transit();
            case OUT_FOR_DELIVERY -> state.outForDelivery();
            case DELIVERED -> state.deliver();
            case EXCEPTION -> state.fail();
            case CREATED -> throw new IllegalStateException("Shipment already exists");
        };
        history.add(new TrackingEvent(next, Instant.now(), note));
    }
}
