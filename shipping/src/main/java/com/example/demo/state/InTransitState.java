package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class InTransitState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.IN_TRANSIT; }
    @Override public ShipmentState outForDelivery() { return new OutForDeliveryState(); }
    @Override public ShipmentState fail() { return new ExceptionState(); }
}
