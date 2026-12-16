
package com.example.demo.command;

import com.example.demo.model.Driver;
import com.example.demo.model.PickupRequest;
import com.example.demo.store.DataStore;

import java.time.LocalDate;
import java.util.List;

public class SchedulePickupCommand implements PickupCommand {

    private final DataStore store = DataStore.getInstance();
    private final List<String> shipmentIds;
    private final String consolidationId;
    private final LocalDate date;
    private final String window;
    private final Driver driver;

    private PickupRequest result;

    // Individual pickup
    public SchedulePickupCommand(
            String shipmentId,
            LocalDate date,
            String window,
            Driver driver
    ) {
        this(List.of(shipmentId), null, date, window, driver);
    }

    // Consolidated pickup
    public SchedulePickupCommand(
            List<String> shipmentIds,
            String consolidationId,
            LocalDate date,
            String window,
            Driver driver
    ) {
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
