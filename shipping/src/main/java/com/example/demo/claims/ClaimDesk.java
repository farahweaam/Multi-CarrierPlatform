package com.example.demo.claims;

import com.example.demo.model.*;

// Factory Method: each subclass decides which processor to create
public abstract class ClaimDesk {
    public abstract String type();
    protected abstract ClaimProcessor createProcessor();

    public ClaimProcessor.Result handle(Shipment s, double value) {
        return createProcessor().process(s, type(), value);
    }
}
