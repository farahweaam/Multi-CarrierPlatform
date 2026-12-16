package com.example.demo.InsuranceStrategy;

import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.Shipment;

public class FastShipInsurance implements InsuranceStrategy {
    public double calculateInsurance(Shipment shipment) {
       double percentage = shipment.price() * 0.05;

    ParcelDimensions dimensions = shipment.dimensions();

    double volume = dimensions.heightCm()
                  * dimensions.widthCm()
                  * dimensions.lengthCm();

    double sizeFee;

    if (volume <= 10000) {
        sizeFee = 5;       // Small
    } else if (volume <= 30000) {
        sizeFee = 10;      // Medium
    } else {
        sizeFee = 15;      // Large
    }

    return percentage + sizeFee;
    }
}