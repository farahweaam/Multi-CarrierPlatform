
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;
import com.example.demo.model.Shipment;
import com.example.demo.model.ShipmentStatus;

import java.util.List;

public class MarkPickupAsPickedUpCommand implements PickupCommand {

    private final PickupRequest pickup;
    private final List<Shipment> shipments;
    private final Driver driver;

    public MarkPickupAsPickedUpCommand(
            PickupRequest pickup,
            Shipment shipment,
            Driver driver
    ) {
        this(pickup, List.of(shipment), driver);
    }

    public MarkPickupAsPickedUpCommand(
            PickupRequest pickup,
            List<Shipment> shipments,
            Driver driver
    ) {
        this.pickup = pickup;
        this.shipments = List.copyOf(shipments);
        this.driver = driver;
    }

    @Override
    public void execute() {
        for (Shipment shipment : shipments) {
            shipment.apply(
                    ShipmentStatus.PICKED_UP,
                    "Shipment picked up by " + driver.getName()
            );
        }

        pickup.markPickedUp();
        driver.release();
    }
}
