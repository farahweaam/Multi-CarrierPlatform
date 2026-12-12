package com.example.demo.notification;

import com.example.demo.model.*;

// Observer: told about every tracking update
public interface ShipmentObserver {
    void onStatusChanged(Shipment shipment, String note);
}
