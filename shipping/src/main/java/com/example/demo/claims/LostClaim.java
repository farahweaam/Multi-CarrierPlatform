package com.example.demo.claims;

import com.example.demo.model.*;

public class LostClaim extends ClaimProcessor {
    protected boolean assess(Shipment s) { return s.status() != ShipmentStatus.DELIVERED && s.status() != ShipmentStatus.CREATED; }
    protected double compensation(double value) { return value; }
}
