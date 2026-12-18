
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
import com.example.demo.model.Role;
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
    private void requirePickupOwnership(User user, String pickupId) {
        if (user.role() == Role.MERCHANT) {
            pickupFacade.ensurePickupBelongsToMerchant(
                    pickupId, user.email()
            );
        }
    }

    private void requireShipmentOwnership(User user, String shipmentId) {
        if (user.role() == Role.MERCHANT) {
            pickupFacade.ensureShipmentBelongsToMerchant(
                    shipmentId, user.email()
            );
        }
    }

    private void requireConsolidationOwnership(User user, String consolidationId) {
        if (user.role() == Role.MERCHANT) {
            pickupFacade.ensureConsolidationBelongsToMerchant(
                    consolidationId, user.email()
            );
        }
    }

    private void requireStaffRole(User user) {
        if (user.role() != Role.ADMIN && user.role() != Role.DISPATCHER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only Admin or Dispatcher can perform this action."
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
        requireShipmentOwnership(user, shipmentId);

        return pickupFacade.schedulePickup(
                shipmentId,
                LocalDate.parse(body.date()),
                body.window(),
                user.email()
        );
    }

    @PostMapping("/consolidations/{consolidationId}")
    public PickupRequest scheduleConsolidated(
            @RequestHeader("X-Token") String token,
            @PathVariable String consolidationId,
            @RequestBody PickupBody body
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);
        requireConsolidationOwnership(user, consolidationId);

        return pickupFacade.scheduleConsolidatedPickup(
                consolidationId,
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

        if (user.role() == Role.MERCHANT) {
            return pickupFacade.getMerchantPickups(user.email());
        }

        return pickupFacade.getAllPickups();
    }

    @GetMapping("/{pickupId}")
    public PickupRequest getOne(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);
        requirePickupOwnership(user, pickupId);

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
        requirePickupOwnership(user, pickupId);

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
        requirePickupOwnership(user, pickupId);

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
        requirePickupOwnership(user, pickupId);

        return pickupFacade.getPickupHistory(pickupId);
    }
    @GetMapping("/shipment/{shipmentId}/history")
    public List<PickupAuditEntry> getShipmentHistory(
            @RequestHeader("X-Token") String token,
            @PathVariable String shipmentId
    ) {
        User user = authenticate(token);
        requirePickupPermission(user);
        requireShipmentOwnership(user, shipmentId);

        return pickupFacade.getShipmentHistory(shipmentId);
    }
    private String requireDriver(User user) {

        if (user.role() != Role.DRIVER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Driver access required."
            );
        }

        String driverId = pickupFacade.getDriverIdForEmail(user.email());

        if (driverId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No driver account is linked to this user."
            );
        }

        return driverId;
    }
    @GetMapping("/my")
    public List<PickupRequest> getMyPickups(
            @RequestHeader("X-Token") String token
    ) {
        User user = authenticate(token);
        String driverId = requireDriver(user);

        return pickupFacade.getDriverPickups(driverId);
    }
    @PostMapping("/{pickupId}/driver-complete")
    public PickupRequest driverComplete(
            @RequestHeader("X-Token") String token,
            @PathVariable String pickupId
    ) {
        User user = authenticate(token);
        String driverId = requireDriver(user);

        return pickupFacade.completeDriverPickup(
                pickupId,
                driverId,
                user.email()
        );
    }
}
