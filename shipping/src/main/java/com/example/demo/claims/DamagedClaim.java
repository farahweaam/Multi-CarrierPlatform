package com.example.demo.claims;

import com.example.demo.model.*;

public class DamagedClaim extends ClaimProcessor {
    protected boolean assess(Shipment s) { return s.status() == ShipmentStatus.DELIVERED; }
    protected double compensation(double value) { return value * 0.5; }
}
