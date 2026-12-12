package com.example.demo.tracking;

import com.example.demo.model.ShipmentStatus;
import java.util.Map;

// Adapter: turns each courier's format into ours
public interface CarrierTrackingAdapter {
    record CarrierUpdate(String shipmentId, ShipmentStatus status, String note) {}
    String carrier();
    CarrierUpdate convert(Map<String, String> raw);
}
