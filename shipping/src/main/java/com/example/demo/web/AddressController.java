// AddressController.java
package com.example.demo.web;

import com.example.demo.model.*;
import com.example.demo.service.AuthService;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import com.example.demo.model.Role;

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
                .filter(a ->
                        user.role() == Role.ADMIN ||
                                a.ownerEmail().equals(user.email())
                )
                .toList();
    }

    @GetMapping("/recipients")
    public List<Address> availableRecipients(
            @RequestHeader("X-Token") String token) {

        User user = auth.currentUser(token);

        if (user.role() != Role.ADMIN &&
                user.role() != Role.MERCHANT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access shared recipient addresses"
            );
        }

        return store.addresses.values().stream()
                .filter(a -> "RECIPIENT".equals(a.type()))
                .toList();
    }

    @PostMapping
    public Address add(@RequestHeader("X-Token") String token, @RequestBody AddressRequest r) {
        User user = auth.currentUser(token);
        if (!"SENDER".equals(r.type()) && !"RECIPIENT".equals(r.type())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

// Customers can only add recipient addresses
        if (user.role() == Role.CUSTOMER && !"RECIPIENT".equals(r.type())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Customers can only add recipient addresses");
        }
        Address a = new Address(UUID.randomUUID().toString(), user.email(),
                r.type(), r.name(), r.street(), r.city());
        store.addresses.put(a.id(), a);
        return a;
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestHeader("X-Token") String token, @PathVariable("id") String id) {
        User user = auth.currentUser(token);
        Address a = store.addresses.get(id);
        if (a == null ||
                (user.role() != Role.ADMIN &&
                        !a.ownerEmail().equals(user.email()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        store.addresses.remove(id);
    }
    private void rejectDispatcher(User user) {
        if (user.role() == Role.DISPATCHER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Dispatchers cannot manage addresses"
            );
        }
    }
}