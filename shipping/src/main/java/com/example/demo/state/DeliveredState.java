package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

public class DeliveredState implements ShipmentState {
    public ShipmentStatus status() { return ShipmentStatus.DELIVERED; }
}
