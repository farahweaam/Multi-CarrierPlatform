package com.example.demo.basePricePlanStrategy;

import com.example.demo.model.Address;
import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.Shipment;

public class FastShipBasePlan implements BasePlanStrategy {
    @Override
    public double calculateBasePrice(Shipment shipment) {

        Address recipientAddress = dataStore.addresses.get(
                shipment.recipientAddressId()
        );

        if (recipientAddress == null) {
            throw new IllegalArgumentException("Recipient address not found");
        }

        ParcelDimensions dimensions = shipment.dimensions();

        if (dimensions == null) {
            throw new IllegalArgumentException("Shipment dimensions are required");
        }

        double volume = dimensions.lengthCm()
                      * dimensions.widthCm()
                      * dimensions.heightCm();

        boolean isCairo = recipientAddress.city().equalsIgnoreCase("Cairo");
        double baseprice;

        if (volume <= 10000)
            baseprice= isCairo ? 70.00 : 90.00;
        else if (volume <= 30000)
            baseprice= isCairo ? 95.00 : 115.00;
        else
            baseprice= isCairo ? 120.00 : 200.00;

        double weightFee = Math.max(0, shipment.weightKg() - 2) * 10.00; //->exclude two kilos
        return baseprice+weightFee;
    }
}