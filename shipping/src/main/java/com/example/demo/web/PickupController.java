
package com.example.demo.web;

import com.example.demo.model.PickupRequest;
import com.example.demo.model.PickupAuditEntry;
import com.example.demo.model.User;
import com.example.demo.service.AuthService;
import com.example.demo.permission.PermissionService;
import com.example.demo.service.PickupFacade;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pickups")
public class PickupController {

    private final PickupFacade pickupFacade;
    private final AuthService authService;
    private final PermissionService permissionService;

    public PickupController(
            PickupFacade pickupFacade,
            AuthService authService,
            PermissionService permissionService
    ) {
        this.pickupFacade = pickupFacade;
        this.authService = authService;
        this.permissionService = permissionService;
    }

    public record PickupBody(String date, String window) {}

    private User authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required."
            );
        }

        return authService.currentUser(token);
    }

    private void requirePickupPermission(User user) {
        if (!permissionService.forUser(user).canSchedulePickup()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to manage pickups."
            );
        }
    }

    @PostMapping("/{shipmentId}")
    public PickupRequest schedule(
            @RequestHeader("X-Token") String token,
            @PathVariable String shipmentId,
            @RequestBody PickupBody body
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.schedulePickup(
                shipmentId,
                LocalDate.parse(body.date()),
                body.window(),
                user.email()
        );
    }

    @GetMapping
    public List<PickupRequest> getAll(
            @RequestHeader("X-Token") String token
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.getAllPickups();
    }

    @GetMapping("/{pickupId}")
    public PickupRequest getOne(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.getPickup(pickupId);
    }

    @PutMapping("/{pickupId}")
    public PickupRequest reschedule(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId,
            @RequestBody PickupBody body
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.reschedulePickup(
                pickupId,
                LocalDate.parse(body.date()),
                body.window(),
                user.email()
        );
    }

    @PostMapping("/{pickupId}/confirm")
    public PickupRequest confirm(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.confirmPickup(pickupId, user.email());
    }

    @PostMapping("/{pickupId}/cancel")
    public PickupRequest cancel(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.cancelPickup(pickupId, user.email());
    }

    @PostMapping("/{pickupId}/complete")
    public PickupRequest complete(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.completePickup(pickupId, user.email());
    }

    @GetMapping("/{pickupId}/history")
    public List<PickupAuditEntry> getHistory(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);

        return pickupFacade.getPickupHistory(pickupId);
    }
}
