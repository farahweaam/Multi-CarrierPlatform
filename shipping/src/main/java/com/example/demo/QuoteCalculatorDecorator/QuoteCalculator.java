package com.example.demo.QuoteCalculatorDecorator;

public abstract class QuoteCalculator {
    double quote;

    public QuoteCalculator(double quote) {
        this.quote = quote;
    }

    public abstract double quoteCalculator();
}