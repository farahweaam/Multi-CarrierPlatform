// PermissionService.java
package com.example.demo.permission;

import com.example.demo.model.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class PermissionService {
    private final Map<Role, PermissionStrategy> strategies = new EnumMap<>(Role.class);

    // Spring passes in every class that implements PermissionStrategy
    public PermissionService(List<PermissionStrategy> all) {
        all.forEach(s -> strategies.put(s.role(), s));
    }

    public PermissionStrategy forUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required."
            );
        }

        PermissionStrategy strategy = strategies.get(user.role());

        if (strategy == null) {
            throw new IllegalStateException(
                    "No permissions configured for role: " + user.role()
            );
        }

        return strategy;
    }
}