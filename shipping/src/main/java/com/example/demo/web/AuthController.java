
package com.example.demo.web;

import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    record RegisterRequest(String email, String password, Role role) {}
    record LoginRequest(String email, String password) {}

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public void register(@RequestBody RegisterRequest r) {
        auth.register(r.email(), r.password(), r.role());
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest r) {
        String token = auth.login(r.email(), r.password());
        User user = auth.currentUser(token);

        return Map.of(
                "token", token,
                "email", user.email(),
                "role", user.role().name()
        );
    }
}
