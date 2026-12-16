
package com.example.demo.permission;

import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.model.Shipment;
import org.springframework.stereotype.Component;

@Component
public class DriverPermissions implements PermissionStrategy {

    @Override
    public Role role() {
        return Role.DRIVER;
    }

    @Override
    public boolean canCreateShipment() {
        return false;
    }

    @Override
    public boolean canSchedulePickup() {
        return false;
    }

    @Override
    public boolean canViewShipment(User user, Shipment shipment) {
        return false;
    }

    @Override
    public boolean canViewAllPickups() {
        return false;
    }

    @Override
    public boolean canManagePickups() {
        return false;
    }

    @Override
    public boolean canViewAssignedPickups() {
        return true;
    }

    public boolean canCompareQuotes() {
        return false;
    }

}
