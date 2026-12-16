
package com.example.demo.permission;

import com.example.demo.model.*;

public interface PermissionStrategy {

    Role role();

    boolean canCreateShipment();

    boolean canSchedulePickup();

    boolean canViewShipment(User user, Shipment shipment);

    boolean canViewAllPickups();

    boolean canManagePickups();

    boolean canViewAssignedPickups();

    public boolean canCompareQuotes();

}
