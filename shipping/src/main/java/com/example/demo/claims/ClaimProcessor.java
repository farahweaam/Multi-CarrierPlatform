package com.example.demo.claims;

import com.example.demo.model.*;

// Template Method: the steps are fixed, subclasses fill in the rules
public abstract class ClaimProcessor {
    public record Result(String shipmentId, String type, boolean approved, double compensation) {}

    public final Result process(Shipment s, String type, double value) {
        boolean approved = value > 0 && assess(s);
        double amount = approved ? compensation(value) : 0;
        return new Result(s.id(), type, approved, amount);
    }

    protected abstract boolean assess(Shipment s);
    protected abstract double compensation(double value);
}
