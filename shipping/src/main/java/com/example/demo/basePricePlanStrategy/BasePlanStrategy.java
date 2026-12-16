package com.example.demo.basePricePlanStrategy;

import com.example.demo.model.Shipment;
import com.example.demo.store.DataStore;

public interface BasePlanStrategy {
    final DataStore dataStore = DataStore.getInstance();
    double calculateBasePrice(Shipment shipment);
}