package com.project.warehouse.dashboard.port;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

// TODO: fake data until tasks 2, 3 and 4 are merged (everything is empty / 0 for now)
@Component
public class InMemoryDashboardDataPort implements DashboardDataPort {

    @Override
    public int palletsInStock() {
        return 0;
    }

    @Override
    public int warehouseCapacity() {
        return 0;
    }

    @Override
    public int trucksExpected(LocalDate day) {
        return 0;
    }

    @Override
    public List<WaitingTruck> waitingTrucks() {
        return List.of();
    }

    @Override
    public List<DailyFlow> dailyFlows(LocalDate from, LocalDate to) {
        return List.of();
    }

    @Override
    public List<ClientStock> stockPerClient() {
        return List.of();
    }

    @Override
    public List<ProductStock> productStocks() {
        return List.of();
    }

    @Override
    public List<ExpiringLot> lotsExpiringBefore(LocalDate date) {
        return List.of();
    }
}
