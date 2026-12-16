
package com.example.demo.store;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicLong;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class DataStore {
    private final AtomicLong shipmentCounter = new AtomicLong(0);
    public final Map<String, User> users =
            new ConcurrentHashMap<>();

    public final Map<String, String> sessions =
            new ConcurrentHashMap<>();

    public final Map<String, Address> addresses =
            new ConcurrentHashMap<>();

    public final List<PickupAuditEntry> pickupAuditHistory =
            new CopyOnWriteArrayList<>();
    // Mutable shipment collection
    public final List<Shipment> shipments =
            new CopyOnWriteArrayList<>(List.of(

            ));

    public final Map<String, String> driverAccounts =
            new ConcurrentHashMap<>();

    // Stores consolidated shipment groups
    public final Map<String, ConsolidatedShipment> consolidations =
            new ConcurrentHashMap<>();

    public String nextShipmentReference() {
        return "SHP-%04d".formatted(shipmentCounter.incrementAndGet());
    }

    public final Map<String, ShipmentLabel> shipmentLabels =
            new ConcurrentHashMap<>();

    public final Map<String, CourierReservation> courierReservations =
            new ConcurrentHashMap<>();

    public final Map<String, PickupRequest> pickupRequests =
            new ConcurrentHashMap<>();

    public final Map<String, Driver> drivers =
            new ConcurrentHashMap<>();
    public DataStore() {
        drivers.put("D1", new Driver("D1", "Ahmed Hassan"));
        drivers.put("D2", new Driver("D2", "Omar Ali"));
        drivers.put("D3", new Driver("D3", "Mohamed Samir"));
        driverAccounts.put("ahmed.driver@ship.com", "D1");
        driverAccounts.put("omar.driver@ship.com", "D2");
        driverAccounts.put("mohamed.driver@ship.com", "D3");
    }
}
