package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.permission.PermissionService;
import com.example.demo.service.*;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
@RequestMapping("/api/aftersales")
public class AfterSalesController {
    record Request(String shipmentId, String type, double value) {}

    private final AuthService auth;
    private final AfterSalesService service;
    private final PermissionService permissions;
    private final DataStore store = DataStore.getInstance();

    public AfterSalesController(AuthService auth, AfterSalesService service,
                                PermissionService permissions) {
        this.auth = auth;
        this.service = service;
        this.permissions = permissions;
    }

    private Shipment find(String token, String reference) {
        User user = auth.currentUser(token);

        return store.shipments.stream()
                .filter(s -> s.reference().equals(reference)
                        && permissions.forUser(user).canViewShipment(user, s))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping("/return")
    public Map<String, String> startReturn(@RequestHeader("Authorization") String token, @RequestBody Request r) {
        return Map.of("message", service.startReturn(find(token, r.shipmentId())));
    }

    @PostMapping("/claim")
    public Map<String, String> claim(@RequestHeader("Authorization") String token, @RequestBody Request r) {
        return Map.of("message", service.claim(find(token, r.shipmentId()), r.type(), r.value()));
    }

    @GetMapping("/report")
    public Map<String, Object> report(@RequestHeader("Authorization") String token) {
        Role role = auth.currentUser(token).role();
        if (role != Role.ADMIN && role != Role.DISPATCHER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return service.report();
    }
}
