package com.example.demo.QuoteCalculatorDecorator;

import com.example.demo.FastShippingStrategy.FastShippingStrategy;
import com.example.demo.model.Shipment;

public class FastShippingAddition extends QuoteDecorator {

    FastShippingStrategy fastShippingStrategy;
    Shipment shipment;

    public FastShippingAddition(double quote, Shipment shipment, FastShippingStrategy fastShippingStrategy) {
        super(quote);
        this.shipment= shipment;
        this.fastShippingStrategy = fastShippingStrategy;
    }

    public double quoteCalculator() {
        return this.quote + this.fastShippingStrategy.fastshippingCalculator(shipment);
    }

}