package com.example.demo.InsuranceStrategy;

import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.Shipment;

public class NileExpressInsurance implements InsuranceStrategy {

    public double calculateInsurance(Shipment shipment) {
       double percentage = shipment.price() * 0.02;

    ParcelDimensions dimensions = shipment.dimensions();

    double volume = dimensions.heightCm()
                  * dimensions.widthCm()
                  * dimensions.lengthCm();

    double sizeFee;

    if (volume <= 10000) {
        sizeFee = 15;       // Small
    } else if (volume <= 30000) {
        sizeFee = 20;      // Medium
    } else {
        sizeFee = 25;      // Large
    }

    return percentage + sizeFee;
    }
}