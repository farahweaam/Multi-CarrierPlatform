
package com.example.demo.model;

public class Driver {

    private final String id;
    private final String name;
    private boolean available;

    public Driver(String id, String name) {
        this.id = id;
        this.name = name;
        this.available = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public synchronized boolean isAvailable() {
        return available;
    }

    public synchronized boolean assign() {
        if (!available) {
            return false;
        }

        available = false;
        return true;
    }

    public synchronized void release() {
        available = true;
    }
}
