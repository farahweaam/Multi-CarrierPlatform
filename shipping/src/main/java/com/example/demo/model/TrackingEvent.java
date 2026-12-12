package com.example.demo.model;

import java.time.Instant;

public record TrackingEvent(ShipmentStatus status, Instant time, String note) {}
