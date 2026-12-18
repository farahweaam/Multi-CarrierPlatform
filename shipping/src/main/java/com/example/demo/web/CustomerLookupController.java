package com.example.demo.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.service.AuthService;
import com.example.demo.store.DataStore;

@RestController
@RequestMapping("/api/customers")
public class CustomerLookupController {

    record RecipientAddressView(String id, String name, String street, String city) {}

    private final AuthService auth;
    private final DataStore store = DataStore.getInstance();

    public CustomerLookupController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/addresses")
    public List<RecipientAddressView> recipientAddresses(
            @RequestHeader("X-Token") String token,
            @RequestParam String email) {

        User user = auth.currentUser(token);

        if (user.role() != Role.ADMIN && user.role() != Role.MERCHANT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        String customerEmail = email.trim();
        if (customerEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Customer email is required");
        }

        return store.addresses.values().stream()
                .filter(a -> "RECIPIENT".equals(a.type())
                        && a.ownerEmail().equalsIgnoreCase(customerEmail))
                .map(a -> new RecipientAddressView(a.id(), a.name(), a.street(), a.city()))
                .toList();
    }
}