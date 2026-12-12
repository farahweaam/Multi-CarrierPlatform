package com.example.demo.state;

import com.example.demo.model.ShipmentStatus;

// Every move is rejected unless a concrete state overrides it
public interface ShipmentState {
    ShipmentStatus status();

    default ShipmentState pickUp() { throw invalid("pick up"); }
    default ShipmentState transit() { throw invalid("move to transit"); }
    default ShipmentState outForDelivery() { throw invalid("send out for delivery"); }
    default ShipmentState deliver() { throw invalid("deliver"); }
    default ShipmentState fail() { throw invalid("report an exception"); }

    private IllegalStateException invalid(String action) {
        return new IllegalStateException("Cannot " + action + " while " + status());
    }
}
