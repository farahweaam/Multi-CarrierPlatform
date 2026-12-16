package com.example.demo.QuoteCalculatorDecorator;

import com.example.demo.FragileHandlingStrategy.FragileHandlingStrategy;
import com.example.demo.model.Shipment;

public class FragileHandlingAddition extends QuoteDecorator {
    Shipment shipment;
    FragileHandlingStrategy fragileHandlingStrategy;

    public FragileHandlingAddition(double quote, Shipment shipment, FragileHandlingStrategy fragileHandlingStrategy) {
        super(quote);
        this.shipment = shipment;
        this.fragileHandlingStrategy = fragileHandlingStrategy;
    }

    public double quoteCalculator() {
        return this.quote + this.fragileHandlingStrategy.fragileHandlingCalculator(this.shipment);
    }
}