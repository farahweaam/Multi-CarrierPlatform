package com.example.demo.FastShippingStrategy;

import com.example.demo.model.Shipment;

public interface FastShippingStrategy {
    public double fastshippingCalculator(Shipment shipment);
}