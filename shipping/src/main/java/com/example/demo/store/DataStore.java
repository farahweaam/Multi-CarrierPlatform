// store/DataStore.java
package com.example.demo.store;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DataStore {
    public final Map<String, User> users = new ConcurrentHashMap<>();      // email -> user
    public final Map<String, String> sessions = new ConcurrentHashMap<>(); // token -> email
    public final Map<String, Address> addresses = new ConcurrentHashMap<>();
    public final List<Shipment> shipments = List.of(
            new Shipment("S1", "mona@shop.com", "ali@mail.com"),
            new Shipment("S2", "other@shop.com", "sara@mail.com"));
}