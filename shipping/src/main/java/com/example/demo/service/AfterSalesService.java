package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.claims.*;
import com.example.demo.returns.*;
import com.example.demo.store.DataStore;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AfterSalesService {
    private final DataStore store;
    private final List<ClaimDesk> desks;
    private final Set<String> returns = new LinkedHashSet<>();
    private final List<ClaimProcessor.Result> claims = new ArrayList<>();

    public AfterSalesService(DataStore store, List<ClaimDesk> desks) {
        this.store = store;
        this.desks = desks;
    }

    public synchronized String startReturn(Shipment s) {
        ReturnHandler chain = new DeliveredCheck(
                new ReturnWindowCheck(new DuplicateCheck(null, returns)));
        String problem = chain.check(s);
        if (problem != null) return "Return rejected: " + problem;
        returns.add(s.id());
        return "Return started for " + s.id();
    }

    public synchronized String claim(Shipment s, String type, double value) {
        if (claims.stream().anyMatch(c -> c.approved() && c.shipmentId().equals(s.id())))
            return "This shipment already has an approved claim";
        ClaimDesk desk = desks.stream().filter(d -> d.type().equals(type)).findFirst().orElse(null);
        if (desk == null) return "Unknown claim type";
        var result = desk.handle(s, value);
        claims.add(result);
        return result.approved() ? "Claim approved: " + result.compensation() + " EGP" : "Claim rejected";
    }

    public synchronized Map<String, Object> report() {
        long total = store.shipments.size();
        long delivered = store.shipments.stream().filter(s -> s.status() == ShipmentStatus.DELIVERED).count();
        long exceptions = store.shipments.stream().filter(s -> s.history().stream()
                .anyMatch(e -> e.status() == ShipmentStatus.EXCEPTION)).count();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("Shipments", total);
        r.put("Delivered", delivered);
        r.put("With exceptions", exceptions);
        r.put("Delivery rate %", total == 0 ? 0 : 100 * delivered / total);
        r.put("Returns", returns.size());
        r.put("Claims", claims.size());
        r.put("Compensation cost (EGP)", claims.stream().mapToDouble(ClaimProcessor.Result::compensation).sum());
        return r;
    }
}
