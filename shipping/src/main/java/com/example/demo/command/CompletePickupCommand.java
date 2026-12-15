
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;
import com.example.demo.model.Shipment;
import com.example.demo.model.ShipmentStatus;

public class CompletePickupCommand implements PickupCommand {

    private final PickupRequest pickup;
    private final Shipment shipment;
    private final Driver driver;

    public CompletePickupCommand(
            PickupRequest pickup,
            Shipment shipment,
            Driver driver
    ) {
        this.pickup = pickup;
        this.shipment = shipment;
        this.driver = driver;
    }

    @Override
    public void execute() {
        shipment.apply(
                ShipmentStatus.PICKED_UP,
                "Shipment picked up by " + driver.getName()
        );

        pickup.complete();
        driver.release();
    }
}
