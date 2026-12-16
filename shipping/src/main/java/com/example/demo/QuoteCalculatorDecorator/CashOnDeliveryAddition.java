package com.example.demo.QuoteCalculatorDecorator;

import com.example.demo.CashOnDeliveryStrategy.CashOnDeliveryStrategy;

public class CashOnDeliveryAddition extends QuoteDecorator {
    CashOnDeliveryStrategy CODStrategy;

    public CashOnDeliveryAddition(double quote, CashOnDeliveryStrategy CODStrategy) {
        super(quote);
        this.CODStrategy = CODStrategy;
    }

    public double quoteCalculator() {
        return this.quote + this.CODStrategy.calculateCOD();
    }
}