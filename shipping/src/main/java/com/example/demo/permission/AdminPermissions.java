
package com.example.demo.permission;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class AdminPermissions implements PermissionStrategy {

    @Override
    public Role role() {
        return Role.ADMIN;
    }

    @Override
    public boolean canCreateShipment() {
        return true;
    }

    @Override
    public boolean canSchedulePickup() {
        return true;
    }

    @Override
    public boolean canViewShipment(User user, Shipment shipment) {
        return true;
    }

    @Override
    public boolean canViewAllPickups() {
        return true;
    }

    @Override
    public boolean canManagePickups() {
        return true;
    }

    @Override
    public boolean canViewAssignedPickups() {
        return true;
    }

    @Override
    public boolean canCompareQuotes() {
        return true;
    }
}
