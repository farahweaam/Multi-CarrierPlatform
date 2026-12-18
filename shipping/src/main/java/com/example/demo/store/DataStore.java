
package com.example.demo.store;

import com.example.demo.model.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class DataStore {
        private final AtomicLong shipmentCounter = new AtomicLong(3);
        private final AtomicLong referenceCounter = new AtomicLong(1002);
        private static final DataStore INSTANCE = new DataStore();
        public final Map<String, User> users = new ConcurrentHashMap<>();

        public final Map<String, String> sessions = new ConcurrentHashMap<>();

        public final Map<String, Address> addresses = new ConcurrentHashMap<>();

        public final List<PickupAuditEntry> pickupAuditHistory = new CopyOnWriteArrayList<>();
        // Mutable shipment collection
        public final List<Shipment> shipments = new CopyOnWriteArrayList<>(List.of(
                        new Shipment(
                                        "SHP001",
                                        "REF1001",
                                        "merchant@shop.com",
                                        "customer2@test.com",
                                        "A4",
                                        "A3",
                                        5.0,
                                        "STANDARD",
                                        List.of("Books", "Notebook", "Pens"),
                                        new ParcelDimensions(40, 30, 15),
                                        2500.0,
                                        "FastShip",
                                        95.0),
                        new Shipment(
                                        "SHP002",
                                        "REF1002",
                                        "merchant@shop.com",
                                        "customer1@test.com",
                                        "A2",
                                        "A1",
                                        5.0,
                                        "STANDARD",
                                        List.of("Books", "Notebook", "Pens"),
                                        new ParcelDimensions(40, 30, 15),
                                        2500.0,
                                        "NileExpress",
                                        110.0)));

        public String nextShipmentReference() {
                return "REF%04d".formatted(referenceCounter.incrementAndGet());
        }

        public String nextShipmentId() {
                return "SHP%03d".formatted(shipmentCounter.incrementAndGet());
        }

        public final Map<String, String> driverAccounts = new ConcurrentHashMap<>();

        // Stores consolidated shipment groups
        public final Map<String, ConsolidatedShipment> consolidations = new ConcurrentHashMap<>();

        public final Map<String, ShipmentLabel> shipmentLabels = new ConcurrentHashMap<>();

        public final Map<String, CourierReservation> courierReservations = new ConcurrentHashMap<>();

        public final Map<String, PickupRequest> pickupRequests = new ConcurrentHashMap<>();

        public final Map<String, Driver> drivers = new ConcurrentHashMap<>();

        private DataStore() {
                drivers.put("D1", new Driver("D1", "Ahmed Hassan"));
                drivers.put("D2", new Driver("D2", "Omar Ali"));
                drivers.put("D3", new Driver("D3", "Mohamed Samir"));
                driverAccounts.put("ahmed.driver@ship.com", "D1");
                driverAccounts.put("omar.driver@ship.com", "D2");
                driverAccounts.put("mohamed.driver@ship.com", "D3");

                Address customerAddress1 = new Address(
                                "A1", "customer1@test.com", "RECIPIENT",
                                "Ahmed", "Nasr City", "Cairo", "customer1@test.com");

                Address merchantAddress1 = new Address(
                                "A2", "merchant@shop.com", "SENDER",
                                "Store 1", "Heliopolis", "Cairo", "merchant@shop.com");

                Address customerAddress2 = new Address(
                                "A3", "customer2@test.com", "RECIPIENT",
                                "Sara", "Maadi", "Cairo", "customer2@test.com");

                Address merchantAddress2 = new Address(
                                "A4", "merchant@shop.com", "SENDER",
                                "Store 2", "Dokki", "Giza", "merchant@shop.com");

                addresses.put(customerAddress1.id(), customerAddress1);
                addresses.put(merchantAddress1.id(), merchantAddress1);
                addresses.put(customerAddress2.id(), customerAddress2);
                addresses.put(merchantAddress2.id(), merchantAddress2);

        }

        public static DataStore getInstance() {
                return INSTANCE;
        }
}
