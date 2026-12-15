
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;
import com.example.demo.store.DataStore;

import java.time.LocalDate;

public class SchedulePickupCommand implements PickupCommand {

    private final DataStore store;
    private final String shipmentId;
    private final LocalDate date;
    private final String window;
    private final Driver driver;

    private PickupRequest result;

    public SchedulePickupCommand(
            DataStore store,
            String shipmentId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this.store = store;
        this.shipmentId = shipmentId;
        this.date = date;
        this.window = window;
        this.driver = driver;
    }

    @Override
    public void execute() {
        result = new PickupRequest(shipmentId, date, window, driver);
        store.pickupRequests.put(result.getId(), result);
    }

    public PickupRequest getResult() {
        return result;
    }
}
