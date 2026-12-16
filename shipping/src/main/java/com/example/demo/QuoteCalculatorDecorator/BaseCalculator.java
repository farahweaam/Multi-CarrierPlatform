package com.example.demo.QuoteCalculatorDecorator;

public class BaseCalculator extends QuoteCalculator {
    public BaseCalculator(double quote)
    {
        super(quote);
    }

    public double quoteCalculator(){
        return this.quote;
    }
}