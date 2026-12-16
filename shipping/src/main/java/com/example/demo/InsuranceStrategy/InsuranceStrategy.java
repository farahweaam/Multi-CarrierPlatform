package com.example.demo.InsuranceStrategy;

import com.example.demo.model.Shipment;

public interface InsuranceStrategy {
    public double calculateInsurance(Shipment shipment);
}