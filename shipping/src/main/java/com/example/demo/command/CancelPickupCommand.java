
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;

public class CancelPickupCommand implements PickupCommand {

    private final PickupRequest pickup;
    private final Driver driver;

    public CancelPickupCommand(PickupRequest pickup, Driver driver) {
        this.pickup = pickup;
        this.driver = driver;
    }

    @Override
    public void execute() {
        pickup.cancel();
        driver.release();
    }
}
