package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class PickedUpState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.PICKED_UP; }
    @Override public ShipmentState transit() { return new InTransitState(); }
    @Override public ShipmentState fail() { return new ExceptionState(); }
}
