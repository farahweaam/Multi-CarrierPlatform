package com.example.demo.FastShippingStrategy;

import com.example.demo.model.Shipment;

public class FastShipFastShipping implements FastShippingStrategy {

    @Override
    public double fastshippingCalculator(Shipment shipment) {

        return switch (shipment.service().toUpperCase()) {
            case "STANDARD" -> 0.0;
            case "EXPRESS" -> 60.0;
            case "OVERNIGHT" -> 100.0;
            default -> throw new IllegalArgumentException(
                "Invalid shipping service: " + shipment.service()
            );
        };
    }
}