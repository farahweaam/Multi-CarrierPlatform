package com.example.demo.QuoteCalculatorDecorator;

import com.example.demo.InsuranceStrategy.InsuranceStrategy;
import com.example.demo.model.Shipment;

public class InsuranceAddition extends QuoteDecorator {

    Shipment shipment;
    InsuranceStrategy insuranceStrategy;

    public InsuranceAddition(double quote,
            Shipment shipment,
            InsuranceStrategy insuranceStrategy) {
        super(quote);
        this.shipment = shipment;
        this.insuranceStrategy = insuranceStrategy;
    }

    public double quoteCalculator() {
        return this.quote + insuranceStrategy.calculateInsurance(shipment);
    }
}