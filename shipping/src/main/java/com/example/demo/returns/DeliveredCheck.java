package com.example.demo.returns;

import com.example.demo.model.*;

public class DeliveredCheck extends ReturnHandler {
    public DeliveredCheck(ReturnHandler next) { super(next); }
    protected String problem(Shipment s) {
        return s.status() == ShipmentStatus.DELIVERED ? null : "Shipment is not delivered yet";
    }
}
