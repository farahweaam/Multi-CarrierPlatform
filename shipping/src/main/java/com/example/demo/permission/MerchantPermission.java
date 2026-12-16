
package com.example.demo.permission;

import org.springframework.stereotype.Component;

import com.example.demo.model.Role;
import com.example.demo.model.Shipment;
import com.example.demo.model.User;

@Component
public class MerchantPermission implements PermissionStrategy {

    @Override
    public Role role() {
        return Role.MERCHANT;
    }

    @Override
    public boolean canCreateShipment() {
        return true;
    }

    @Override
    public boolean canSchedulePickup() {
        return false;
    }

    @Override
    public boolean canViewShipment(User user, Shipment shipment) {
        return shipment.merchantEmail().equals(user.email());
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
        return true;
    }

}
