package com.example.demo.service;

import org.springframework.stereotype.Service;

import com.example.demo.ConfigurationFactory.CarrierConfiguration;
import com.example.demo.ConfigurationFactory.ConfigurationFactory;
import com.example.demo.QuoteCalculatorDecorator.CashOnDeliveryAddition;
import com.example.demo.QuoteCalculatorDecorator.FastShippingAddition;
import com.example.demo.QuoteCalculatorDecorator.FragileHandlingAddition;
import com.example.demo.QuoteCalculatorDecorator.InsuranceAddition;
import com.example.demo.model.Shipment;
import com.example.demo.model.User;
import com.example.demo.model.QuoteBreakdown;
import com.example.demo.permission.PermissionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class QuoteService {
    private final ConfigurationFactory configurationFactory;
    private final PermissionService permissionService;

    public QuoteService(ConfigurationFactory configurationFactory,
                        PermissionService permissionService) {
        this.configurationFactory = configurationFactory;
        this.permissionService = permissionService;
    }

    public QuoteBreakdown calculateQuote(
            User user,
            Shipment shipment,
            String courierName,
            boolean insured,
            boolean fragile,
            boolean fastDelivery,
            boolean cashOnDelivery) {

        // Check permissions
        if (!permissionService.forUser(user).canCompareQuotes()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to compare quotes."
            );
        }

        // Get carrier configuration
        CarrierConfiguration config =
                configurationFactory.getConfigurationFactory(courierName);

        // Calculate base price
        double basePrice =
                config.getBasePlanStrategy().calculateBasePrice(shipment);

        double fullPrice = basePrice;

        // Store each decorator's individual contribution
        double insurancePrice = 0;
        double codPrice = 0;
        double fragilePrice = 0;
        double fastShippingPrice = 0;

        if (insured) {
            double updatedPrice = new InsuranceAddition(
                    fullPrice, shipment, config.getInsuranceStrategy()
            ).quoteCalculator();

            insurancePrice = updatedPrice - fullPrice;
            fullPrice = updatedPrice;
        }

        if (fragile) {
            double updatedPrice = new FragileHandlingAddition(
                    fullPrice, shipment, config.getFragileHandlingStrategy()
            ).quoteCalculator();

            fragilePrice = updatedPrice - fullPrice;
            fullPrice = updatedPrice;
        }

        if (fastDelivery) {
            double updatedPrice = new FastShippingAddition(
                    fullPrice, shipment, config.getFastShippingStrategy()
            ).quoteCalculator();

            fastShippingPrice = updatedPrice - fullPrice;
            fullPrice = updatedPrice;
        }

        if (cashOnDelivery) {
            double updatedPrice = new CashOnDeliveryAddition(
                    fullPrice, config.getCashOnDeliveryStrategy()
            ).quoteCalculator();

            codPrice = updatedPrice - fullPrice;
            fullPrice = updatedPrice;
        }

        return new QuoteBreakdown(
                basePrice,
                insurancePrice,
                codPrice,
                fragilePrice,
                fastShippingPrice,
                fullPrice
        );
    }
}