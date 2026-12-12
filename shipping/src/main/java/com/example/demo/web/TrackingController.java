package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.notification.CustomerNotifier;
import com.example.demo.permission.PermissionService;
import com.example.demo.service.*;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {
    private final AuthService auth;
    private final TrackingService tracking;
    private final PermissionService permissions;
    private final CustomerNotifier notifier;
    private final DataStore store;

    public TrackingController(AuthService auth, TrackingService tracking, PermissionService permissions,
                              CustomerNotifier notifier, DataStore store) {
        this.auth = auth;
        this.tracking = tracking;
        this.permissions = permissions;
        this.notifier = notifier;
        this.store = store;
    }

    @GetMapping
    public List<Shipment> shipments(@RequestHeader(value = "Authorization", required = false) String token) {
        User user = auth.currentUser(token);
        return store.shipments.stream()
                .filter(s -> permissions.forUser(user).canViewShipment(user, s)).toList();
    }

    @GetMapping("/notifications")
    public List<CustomerNotifier.Notification> notifications(
            @RequestHeader(value = "Authorization", required = false) String token) {
        return notifier.forEmail(auth.currentUser(token).email());
    }

    @PostMapping("/import/{carrier}")
    public List<String> importEvents(@RequestHeader(value = "Authorization", required = false) String token,
                                     @PathVariable String carrier,
                                     @RequestBody List<Map<String, String>> events) {
        Role role = auth.currentUser(token).role();
        if (role != Role.DISPATCHER && role != Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return tracking.importEvents(carrier, events);
    }
}
