package com.example.demo.model;

public record QuoteBreakdown(
        double basePrice,
        double insurancePrice,
        double codPrice,
        double fragilePrice,
        double fastShippingPrice,
        double totalPrice) {
}