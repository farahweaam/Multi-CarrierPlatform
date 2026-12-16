// service/AuthService.java
package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.store.DataStore;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class AuthService {
    private final DataStore store;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(DataStore store) {
        this.store = store;
        // Demo staff accounts
        save("admin@ship.com", "admin123", Role.ADMIN);
        save("dispatch@ship.com", "dispatch123", Role.DISPATCHER);
        saveDriver(
                "ahmed.driver@ship.com",
                "driver123",
                "D1"
        );

        saveDriver(
                "omar.driver@ship.com",
                "driver123",
                "D2"
        );

        saveDriver(
                "mohamed.driver@ship.com",
                "driver123",
                "D3"
        );
        // Seeded test accounts
        save("merchant@merchant.com", "123456", Role.MERCHANT);

        save("test2@test.com", "123456", Role.CUSTOMER);

        save("test@test.com", "123456", Role.CUSTOMER);
    }

    public void register(String email, String password, Role role) {
        if (email == null || email.isBlank() || password == null || password.length() < 6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (role != Role.MERCHANT && role != Role.CUSTOMER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!save(email, password, role)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email is already registered. Please sign in or use another email."
            );
        }
    }

    private boolean save(String email, String password, Role role) {
        User user = new User(email, encoder.encode(password), role);
        return store.users.putIfAbsent(email, user) == null;
    }

    public String login(String email, String password) {
        User user = email == null ? null : store.users.get(email);
        if (user == null || password == null || !encoder.matches(password, user.passwordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String token = UUID.randomUUID().toString();
        store.sessions.put(token, email);
        return token;
    }

    public User currentUser(String token) {
        String email = token == null ? null : store.sessions.get(token);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return store.users.get(email);
    }
    private void saveDriver(
            String email,
            String password,
            String driverId
    ) {
        User user = new User(
                email,
                encoder.encode(password),
                Role.DRIVER
        );

        store.users.putIfAbsent(email, user);
        store.driverAccounts.putIfAbsent(email, driverId);
    }
}