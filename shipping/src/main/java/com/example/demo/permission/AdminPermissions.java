// AdminPermissions.java
package com.example.demo.permission;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class AdminPermissions implements PermissionStrategy {
    public Role role() { return Role.ADMIN; }
    public boolean canCreateShipment() { return true; }
    public boolean canSchedulePickup() { return true; }
    public boolean canViewShipment(User user, Shipment shipment) {
        return true;
    }
}