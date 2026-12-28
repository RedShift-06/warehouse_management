package com.project.warehouse.dashboard.port;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// numbers the dashboard needs from the other modules (stock = task 4, warehouse = task 2, trucks = task 3)
public interface DashboardDataPort {

    int palletsInStock();

    // total capacity of all locations, in pallets
    int warehouseCapacity();

    // appointments of the day
    int trucksExpected(LocalDate day);

    // trucks checked in but not yet at a dock
    List<WaitingTruck> waitingTrucks();

    List<DailyFlow> dailyFlows(LocalDate from, LocalDate to);

    List<ClientStock> stockPerClient();

    List<ProductStock> productStocks();

    List<ExpiringLot> lotsExpiringBefore(LocalDate date);

    record WaitingTruck(UUID truckId, String plateNumber, LocalDateTime checkedInAt) {
    }

    record DailyFlow(LocalDate day, int palletsIn, int palletsOut) {
    }

    record ClientStock(UUID clientId, String clientName, int pallets) {
    }

    // alertThreshold = threshold set on the product, null -> default from application.properties
    record ProductStock(UUID clientId, UUID productId, String productName, int pallets, Integer alertThreshold) {
    }

    record ExpiringLot(UUID lotId, String lotNumber, UUID clientId, LocalDate expiryDate, int pallets) {
    }
}
