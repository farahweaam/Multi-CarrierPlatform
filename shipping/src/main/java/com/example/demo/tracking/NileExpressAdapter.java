package com.example.demo.tracking;

import com.example.demo.model.ShipmentStatus;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class NileExpressAdapter implements CarrierTrackingAdapter {
    public String carrier() { return "nile"; }

    public CarrierUpdate convert(Map<String, String> raw) {
        ShipmentStatus status = switch (String.valueOf(raw.get("stage"))) {
            case "picked-up" -> ShipmentStatus.PICKED_UP;
            case "in-transit" -> ShipmentStatus.IN_TRANSIT;
            case "with-driver" -> ShipmentStatus.OUT_FOR_DELIVERY;
            case "delivered" -> ShipmentStatus.DELIVERED;
            case "failed" -> ShipmentStatus.EXCEPTION;
            default -> throw new IllegalArgumentException("Unknown stage");
        };
        return new CarrierUpdate(raw.get("trackingNo"), status, raw.get("remark"));
    }
}
