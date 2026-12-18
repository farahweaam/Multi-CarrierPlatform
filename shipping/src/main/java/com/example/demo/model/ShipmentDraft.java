package com.example.demo.model;

import java.util.List;

public record ShipmentDraft(
        String customerEmail,
        String senderAddressId,
        String recipientAddressId,
        double weightKg,
        String service,
        List<String> contents,
        ParcelDimensions dimensions) {}