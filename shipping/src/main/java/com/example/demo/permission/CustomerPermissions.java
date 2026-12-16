
package com.example.demo.permission;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class CustomerPermissions implements PermissionStrategy {

    @Override
    public Role role() {
        return Role.CUSTOMER;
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
        return shipment.customerEmail().equals(user.email());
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
        return false;
    }

    public boolean canCompareQuotes() {
        return false;
    }

}
