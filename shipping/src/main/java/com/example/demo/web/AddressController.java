package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.service.AuthService;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    record AddressRequest(String ownerEmail, String type, String name,
            String street, String city) {
    }

    private final AuthService auth;
    private final DataStore store = DataStore.getInstance();

    public AddressController(AuthService auth) {
        this.auth = auth;
    }

    // Addresses the user owns or created (admins see everything)
    @GetMapping
    public List<Address> list(@RequestHeader("X-Token") String token) {
        User user = auth.currentUser(token);
        rejectDispatcher(user);

        return store.addresses.values().stream()
                .filter(a -> user.role() == Role.ADMIN || ownsOrCreated(user, a))
                .toList();
    }

    // Recipients on this merchant's own shipments only
    @GetMapping("/recipients")
    public List<Address> availableRecipients(
            @RequestHeader("X-Token") String token) {

        User user = auth.currentUser(token);

        if (user.role() != Role.ADMIN && user.role() != Role.MERCHANT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You cannot access recipient addresses");
        }

        Set<String> usedRecipientIds = new HashSet<>();
        for (Shipment s : store.shipments) {
            if (user.role() == Role.ADMIN
                    || user.email().equalsIgnoreCase(s.merchantEmail())) {
                usedRecipientIds.add(s.recipientAddressId());
            }
        }

        return store.addresses.values().stream()
                .filter(a -> "RECIPIENT".equals(a.type()))
                .filter(a -> usedRecipientIds.contains(a.id()))
                .toList();
    }

    @PostMapping
    public Address add(@RequestHeader("X-Token") String token,
            @RequestBody AddressRequest r) {
        User user = auth.currentUser(token);
        rejectDispatcher(user);

        if (r == null || isBlank(r.type()) || isBlank(r.name())
                || isBlank(r.street()) || isBlank(r.city())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Name, street and city are required");
        }

        String type = r.type().trim().toUpperCase();
        if (!"SENDER".equals(type) && !"RECIPIENT".equals(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid address type");
        }

        String owner;
        if (user.role() == Role.CUSTOMER) {
            if (!"RECIPIENT".equals(type)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Customers can only add recipient addresses");
            }
            owner = user.email();
        } else if ("RECIPIENT".equals(type)) {
            if (isBlank(r.ownerEmail()) || !r.ownerEmail().contains("@")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "A valid customer email is required");
            }
            owner = r.ownerEmail().trim().toLowerCase();
        } else {
            owner = user.email();
        }

        Address a = new Address(UUID.randomUUID().toString(), owner, type,
                r.name().trim(), r.street().trim(), r.city().trim(),
                user.email());
        store.addresses.put(a.id(), a);
        return a;
    }

    // The owner or the creator (or an admin) can delete
    @DeleteMapping("/{id}")
    public void delete(@RequestHeader("X-Token") String token,
            @PathVariable("id") String id) {
        User user = auth.currentUser(token);
        rejectDispatcher(user);

        Address a = store.addresses.get(id);
        if (a == null || (user.role() != Role.ADMIN && !ownsOrCreated(user, a))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        boolean inUse = store.shipments.stream()
                .anyMatch(s -> id.equals(s.recipientAddressId()) || id.equals(s.senderAddressId()));

        if (inUse) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This address is used by a shipment and can't be deleted.");
        }
        store.addresses.remove(id);
    }

    private static boolean ownsOrCreated(User user, Address a) {
        return user.email().equalsIgnoreCase(a.ownerEmail())
                || user.email().equalsIgnoreCase(a.createdBy());
    }

    private void rejectDispatcher(User user) {
        if (user.role() == Role.DISPATCHER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Dispatchers cannot manage addresses");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}