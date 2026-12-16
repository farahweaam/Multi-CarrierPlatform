package com.example.demo.ConfigurationFactory;

import org.springframework.stereotype.Component;

import com.example.demo.CashOnDeliveryStrategy.FastShipCoD;
import com.example.demo.CashOnDeliveryStrategy.NileExpressCoD;
import com.example.demo.FastShippingStrategy.FastShipFastShipping;
import com.example.demo.FastShippingStrategy.NileExpressFastShipping;
import com.example.demo.FragileHandlingStrategy.FastShipFragileHandling;
import com.example.demo.FragileHandlingStrategy.NileExpressFragileHandling;
import com.example.demo.InsuranceStrategy.FastShipInsurance;
import com.example.demo.InsuranceStrategy.NileExpressInsurance;
import com.example.demo.basePricePlanStrategy.FastShipBasePlan;
import com.example.demo.basePricePlanStrategy.NileExpressBasePlan;

@Component // it's a component that spring boot is going to create an object of this class
           // and keep track of it
// We are not using Service since it's not a business logic class
public class ConfigurationFactory {

    public CarrierConfiguration getConfigurationFactory(String courierName) {
        return switch (courierName.toLowerCase()) {
            case "fastship" -> new CarrierConfiguration(
                    new FastShipBasePlan(), new FastShipInsurance(),
                    new FastShipFragileHandling(), new FastShipFastShipping(),
                    new FastShipCoD());

            case "nileexpress" -> new CarrierConfiguration(new NileExpressBasePlan(), new NileExpressInsurance(),
                    new NileExpressFragileHandling(), new NileExpressFastShipping(),
                    new NileExpressCoD());

            default -> throw new IllegalArgumentException("Unknown Carrier " + courierName);

        };
    }
}