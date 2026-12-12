package com.example.demo.tracking;

import com.example.demo.model.ShipmentStatus;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class FastShipAdapter implements CarrierTrackingAdapter {
    public String carrier() { return "fastship"; }

    public CarrierUpdate convert(Map<String, String> raw) {
        ShipmentStatus status = switch (String.valueOf(raw.get("code"))) {
            case "PU" -> ShipmentStatus.PICKED_UP;
            case "IT" -> ShipmentStatus.IN_TRANSIT;
            case "OFD" -> ShipmentStatus.OUT_FOR_DELIVERY;
            case "DL" -> ShipmentStatus.DELIVERED;
            case "EX" -> ShipmentStatus.EXCEPTION;
            default -> throw new IllegalArgumentException("Unknown code");
        };
        return new CarrierUpdate(raw.get("parcel"), status, raw.get("info"));
    }
}
