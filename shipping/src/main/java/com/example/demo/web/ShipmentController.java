// ShipmentController.java
package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.permission.*;
import com.example.demo.service.AuthService;
import com.example.demo.store.DataStore;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {
    private final AuthService auth;
    private final PermissionService permissions;
    private final DataStore store;

    public ShipmentController(AuthService auth, PermissionService permissions, DataStore store) {
        this.auth = auth;
        this.permissions = permissions;
        this.store = store;
    }

    @GetMapping
    public List<Shipment> visible(@RequestHeader("X-Token") String token) {
        User user = auth.currentUser(token);
        PermissionStrategy strategy = permissions.forUser(user);
        return store.shipments.stream()
                .filter(s -> strategy.canViewShipment(user, s))
                .toList();
    }

    @GetMapping("/actions")
    public Map<String, Boolean> actions(@RequestHeader("X-Token") String token) {
        PermissionStrategy strategy = permissions.forUser(auth.currentUser(token));
        return Map.of("createShipment", strategy.canCreateShipment(),
                      "schedulePickup", strategy.canSchedulePickup());
    }
}