// AddressController.java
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
    record AddressRequest(String type, String name, String street, String city) {}

    private final AuthService auth;
    private final DataStore store;

    public AddressController(AuthService auth, DataStore store) {
        this.auth = auth;
        this.store = store;
    }

    @GetMapping
    public List<Address> list(@RequestHeader("X-Token") String token) {
        User user = auth.currentUser(token);
        return store.addresses.values().stream()
                .filter(a -> a.ownerEmail().equals(user.email()))
                .toList();
    }

    @PostMapping
    public Address add(@RequestHeader("X-Token") String token, @RequestBody AddressRequest r) {
        User user = auth.currentUser(token);
        if (!"SENDER".equals(r.type()) && !"RECIPIENT".equals(r.type()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Address a = new Address(UUID.randomUUID().toString(), user.email(),
                r.type(), r.name(), r.street(), r.city());
        store.addresses.put(a.id(), a);
        return a;
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestHeader("X-Token") String token, @PathVariable("id") String id) {
        User user = auth.currentUser(token);
        Address a = store.addresses.get(id);
        if (a == null || !a.ownerEmail().equals(user.email()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        store.addresses.remove(id);
    }
}