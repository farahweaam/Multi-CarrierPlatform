
package com.example.demo.command;

import com.example.demo.model.PickupRequest;

public class ConfirmPickupCommand implements PickupCommand {

    private final PickupRequest pickup;

    public ConfirmPickupCommand(PickupRequest pickup) {
        this.pickup = pickup;
    }

    @Override
    public void execute() {
        pickup.confirm();
    }
}
