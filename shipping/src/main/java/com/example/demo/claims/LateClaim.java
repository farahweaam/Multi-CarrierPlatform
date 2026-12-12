package com.example.demo.claims;

import com.example.demo.model.*;

public class LateClaim extends ClaimProcessor {
    protected boolean assess(Shipment s) { return s.history().stream().anyMatch(e -> e.status() == ShipmentStatus.EXCEPTION); }
    protected double compensation(double value) { return value * 0.2; }
}
