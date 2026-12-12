package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class ExceptionState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.EXCEPTION; }
    @Override public ShipmentState transit() { return new InTransitState(); }
    @Override public ShipmentState outForDelivery() { return new OutForDeliveryState(); }
}
