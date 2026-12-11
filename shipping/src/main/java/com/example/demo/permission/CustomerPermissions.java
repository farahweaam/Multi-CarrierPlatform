// CustomerPermissions.java
package com.example.demo.permission;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class CustomerPermissions implements PermissionStrategy {
    public Role role() { return Role.CUSTOMER; }
    public boolean canCreateShipment() { return false; }
    public boolean canSchedulePickup() { return false; }
    public boolean canViewShipment(User user, Shipment shipment) {
        return shipment.customerEmail().equals(user.email()); 
    }
}