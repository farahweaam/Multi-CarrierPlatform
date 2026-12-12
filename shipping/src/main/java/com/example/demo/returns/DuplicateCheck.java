package com.example.demo.returns;

import com.example.demo.model.*;
import java.util.Set;

public class DuplicateCheck extends ReturnHandler {
    private final Set<String> returned;
    public DuplicateCheck(ReturnHandler next, Set<String> returned) {
        super(next);
        this.returned = returned;
    }
    protected String problem(Shipment s) {
        return returned.contains(s.id()) ? "A return already exists" : null;
    }
}
