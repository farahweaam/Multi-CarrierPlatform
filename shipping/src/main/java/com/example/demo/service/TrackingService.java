package com.example.demo.service;

import com.example.demo.model.Shipment;
import com.example.demo.notification.ShipmentObserver;
import com.example.demo.store.DataStore;
import com.example.demo.tracking.CarrierTrackingAdapter;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class TrackingService {
    private final DataStore store;
    private final List<ShipmentObserver> observers;
    private final List<CarrierTrackingAdapter> adapters;

    public TrackingService(DataStore store, List<ShipmentObserver> observers,
                           List<CarrierTrackingAdapter> adapters) {
        this.store = store;
        this.observers = observers;
        this.adapters = adapters;
    }

    public List<String> importEvents(String carrier, List<Map<String, String>> events) {
        CarrierTrackingAdapter adapter = adapters.stream()
                .filter(a -> a.carrier().equals(carrier)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown carrier"));
        List<String> results = new ArrayList<>();
        for (Map<String, String> raw : events) {
            try {
                var update = adapter.convert(raw);
                Shipment s = store.shipments.stream()
                        .filter(x -> x.id().equals(update.shipmentId())).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Shipment not found"));
                s.apply(update.status(), update.note());
                observers.forEach(o -> o.onStatusChanged(s, update.note()));
                results.add(s.id() + ": " + update.status());
            } catch (IllegalArgumentException | IllegalStateException e) {
                results.add("Skipped: " + e.getMessage());
            }
        }
        return results;
    }
}
