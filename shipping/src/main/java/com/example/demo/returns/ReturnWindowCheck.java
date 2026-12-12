package com.example.demo.returns;

import com.example.demo.model.*;
import java.time.*;

public class ReturnWindowCheck extends ReturnHandler {
    public ReturnWindowCheck(ReturnHandler next) { super(next); }
    protected String problem(Shipment s) {
        Instant limit = Instant.now().minus(Duration.ofDays(14));
        boolean expired = s.history().stream()
                .anyMatch(e -> e.status() == ShipmentStatus.DELIVERED && e.time().isBefore(limit));
        return expired ? "The 14-day return window has passed" : null;
    }
}
