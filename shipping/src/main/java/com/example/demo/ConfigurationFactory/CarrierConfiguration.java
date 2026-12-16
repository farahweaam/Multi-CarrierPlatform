package com.example.demo.ConfigurationFactory;

import com.example.demo.CashOnDeliveryStrategy.CashOnDeliveryStrategy;
import com.example.demo.FastShippingStrategy.FastShippingStrategy;
import com.example.demo.FragileHandlingStrategy.FragileHandlingStrategy;
import com.example.demo.InsuranceStrategy.InsuranceStrategy;
import com.example.demo.basePricePlanStrategy.BasePlanStrategy;

public class CarrierConfiguration {
    private BasePlanStrategy basePricePlanStrategy;
    private InsuranceStrategy insuranceStrategy;
    private FragileHandlingStrategy fragileHandlingStrategy;
    private FastShippingStrategy fastShippingStrategy;
    private CashOnDeliveryStrategy cashOnDeliveryStrategy;

    public CarrierConfiguration(BasePlanStrategy bpStrategy,
            InsuranceStrategy iStrategy, FragileHandlingStrategy fhStrategy,
            FastShippingStrategy fsStrategy, CashOnDeliveryStrategy codStrategy) {
        this.basePricePlanStrategy = bpStrategy;
        this.insuranceStrategy = iStrategy;
        this.fragileHandlingStrategy = fhStrategy;
        this.fastShippingStrategy = fsStrategy;
        this.cashOnDeliveryStrategy = codStrategy;
    }

    public BasePlanStrategy getBasePlanStrategy() {
        return this.basePricePlanStrategy;
    }

    public InsuranceStrategy getInsuranceStrategy() {
        return this.insuranceStrategy;
    }

    public FragileHandlingStrategy getFragileHandlingStrategy() {
        return this.fragileHandlingStrategy;
    }

    public FastShippingStrategy getFastShippingStrategy() {
        return this.fastShippingStrategy;
    }

    public CashOnDeliveryStrategy getCashOnDeliveryStrategy() {
        return this.cashOnDeliveryStrategy;
    }

}