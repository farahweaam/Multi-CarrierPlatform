package com.example.demo.FragileHandlingStrategy;

import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.Shipment;

public class NileExpressFragileHandling implements FragileHandlingStrategy {
    @Override
    public double fragileHandlingCalculator(Shipment shipment) {
        ParcelDimensions dimensions = shipment.dimensions();

        if (dimensions == null) {
            throw new IllegalArgumentException("Shipment dimensions are required");
        }

        double volume = dimensions.lengthCm()
                     * dimensions.widthCm()
                     * dimensions.heightCm();

        if (volume <= 10000) {
            return shipment.price() * 0.1;
        } else if (volume <= 30000) {
            return shipment.price() * 0.2;
        } else {
            return shipment.price() * 0.3;
        }
    }
}