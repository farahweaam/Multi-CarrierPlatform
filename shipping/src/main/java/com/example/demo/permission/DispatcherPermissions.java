
package com.example.demo.permission;

import org.springframework.stereotype.Component;

import com.example.demo.model.Role;
import com.example.demo.model.Shipment;
import com.example.demo.model.User;

@Component
public class DispatcherPermissions implements PermissionStrategy {

    @Override
    public Role role() {
        return Role.DISPATCHER;
    }

    @Override
    public boolean canCreateShipment() {
        return false;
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
        return false;
    }

    public boolean canCompareQuotes() {
        return false;
    }

}
