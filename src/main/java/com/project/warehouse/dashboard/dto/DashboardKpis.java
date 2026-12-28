package com.project.warehouse.dashboard.dto;

import java.math.BigDecimal;

// BF-61, occupancyRate in % (e.g. 72.5)
public record DashboardKpis(
        int palletsInStock,
        int warehouseCapacity,
        BigDecimal occupancyRate,
        int trucksToday,
        int trucksWaiting,
        long exitsToday,
        long openAlerts) {
}
