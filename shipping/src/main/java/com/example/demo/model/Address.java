package com.example.demo.model;

public record Address(String id, String ownerEmail, String type,
                      String name, String street, String city,
                      String createdBy) {}