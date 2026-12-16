package com.example.demo.QuoteCalculatorDecorator;

public abstract class QuoteDecorator extends QuoteCalculator {
    public QuoteDecorator(double quote) {
        super(quote);
    }

    public abstract double quoteCalculator();
}