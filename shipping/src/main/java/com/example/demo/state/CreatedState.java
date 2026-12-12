package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class CreatedState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.CREATED; }
    @Override public ShipmentState pickUp() { return new PickedUpState(); }
}
