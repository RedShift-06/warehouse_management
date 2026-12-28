package com.project.warehouse.dashboard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// thresholds from application.properties (warehouse.alerts.*)
@ConfigurationProperties(prefix = "warehouse.alerts")
public record AlertProperties(
        @DefaultValue("5") int lowStockPallets,
        @DefaultValue("30") int expiryDays,
        @DefaultValue("60") int truckWaitMinutes) {
}
