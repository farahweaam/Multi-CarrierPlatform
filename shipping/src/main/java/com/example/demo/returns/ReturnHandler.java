package com.example.demo.returns;

import com.example.demo.model.*;

// Chain of Responsibility: each check rejects or passes to the next
public abstract class ReturnHandler {
    private final ReturnHandler next;
    protected ReturnHandler(ReturnHandler next) { this.next = next; }

    public String check(Shipment s) {
        String problem = problem(s);
        if (problem != null) return problem;
        return next == null ? null : next.check(s);
    }

    protected abstract String problem(Shipment s);
}
