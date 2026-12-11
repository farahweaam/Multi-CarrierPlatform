// User.java
package com.example.demo.model;
public record User(String email, String passwordHash, Role role) {}