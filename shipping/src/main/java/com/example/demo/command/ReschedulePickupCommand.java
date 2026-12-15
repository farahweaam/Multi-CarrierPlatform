
package com.example.demo.command;

import com.example.demo.model.PickupRequest;
import java.time.LocalDate;

public class ReschedulePickupCommand implements PickupCommand {

    private final PickupRequest pickup;
    private final LocalDate newDate;
    private final String newWindow;

    public ReschedulePickupCommand(
            PickupRequest pickup,
            LocalDate newDate,
            String newWindow
    ) {
        this.pickup = pickup;
        this.newDate = newDate;
        this.newWindow = newWindow;
    }

    @Override
    public void execute() {
        pickup.reschedule(newDate, newWindow);
    }
}
