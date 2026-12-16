
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;
import com.example.demo.store.DataStore;

import java.time.LocalDate;
import java.util.List;

public class SchedulePickupCommand implements PickupCommand {

    private final DataStore store;
    private final List<String> shipmentIds;
    private final String consolidationId;
    private final LocalDate date;
    private final String window;
    private final Driver driver;

    private PickupRequest result;

    // Individual pickup
    public SchedulePickupCommand(
            DataStore store,
            String shipmentId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this(store, List.of(shipmentId), null, date, window, driver);
    }

    // Consolidated pickup
    public SchedulePickupCommand(
            DataStore store,
            List<String> shipmentIds,
            String consolidationId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this.store = store;
        this.shipmentIds = List.copyOf(shipmentIds);
        this.consolidationId = consolidationId;
        this.date = date;
        this.window = window;
        this.driver = driver;
    }

    @Override
    public void execute() {
        result = new PickupRequest(
                shipmentIds,
                consolidationId,
                date,
                window,
                driver
        );

        store.pickupRequests.put(result.getId(), result);
    }

    public PickupRequest getResult() {
        return result;
    }
}
