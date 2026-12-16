package com.example.demo.FragileHandlingStrategy;

import com.example.demo.model.Shipment;

public interface FragileHandlingStrategy {
    public double fragileHandlingCalculator(Shipment shipment);
}