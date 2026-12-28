package com.project.warehouse.outbound.port;

import com.project.warehouse.outbound.service.LotSnapshot;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// what we need from the stock module (task 4)
public interface StockPort {

    // lots of this client's product that can still be picked
    List<LotSnapshot> findAvailableLots(UUID clientId, UUID productId, LocalDate today);

    // creates the OUT movement, must throw if it can't (so ship is rolled back)
    void consume(UUID lotId, int pallets, String reference);
}
