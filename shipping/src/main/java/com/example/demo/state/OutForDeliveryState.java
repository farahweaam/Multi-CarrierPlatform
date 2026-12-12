package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class OutForDeliveryState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.OUT_FOR_DELIVERY; }
    @Override public ShipmentState deliver() { return new DeliveredState(); }
    @Override public ShipmentState fail() { return new ExceptionState(); }
}
