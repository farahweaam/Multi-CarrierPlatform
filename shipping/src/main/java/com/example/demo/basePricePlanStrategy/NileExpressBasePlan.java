package com.example.demo.basePricePlanStrategy;

import com.example.demo.model.Address;
import com.example.demo.model.ParcelDimensions;
import com.example.demo.model.Shipment;

public class NileExpressBasePlan implements BasePlanStrategy {
    @Override
    public double calculateBasePrice(Shipment shipment) {

        Address recipientAddress = dataStore.addresses.get(
                shipment.recipientAddressId());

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
            baseprice = isCairo ? 90.00 : 110.00;
        else if (volume <= 30000)
            baseprice = isCairo ? 110.00 : 135.00;
        else
            baseprice = isCairo ? 170.00 : 200.00;

        double weightFee = Math.max(0, shipment.weightKg() - 5) * 15.00; // ->exclude five kilos

        return baseprice + weightFee;
    }
}