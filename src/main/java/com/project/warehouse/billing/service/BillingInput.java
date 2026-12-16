package com.project.warehouse.billing.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.Objects;

// dailyPallets = pallets in stock each day (missing day = 0)
public record BillingInput(
        YearMonth period,
        Map<LocalDate, Integer> dailyPallets,
        int palletsIn,
        int palletsOut,
        TariffSnapshot tariff) {

    public BillingInput {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(dailyPallets, "dailyPallets");
        Objects.requireNonNull(tariff, "tariff");
        if (palletsIn < 0 || palletsOut < 0) {
            throw new IllegalArgumentException("palletsIn and palletsOut must be >= 0");
        }
        dailyPallets.forEach((day, pallets) -> {
            Objects.requireNonNull(day, "day");
            if (!YearMonth.from(day).equals(period)) {
                throw new IllegalArgumentException(day + " is outside the billed month " + period);
            }
            if (pallets == null || pallets < 0) {
                throw new IllegalArgumentException("Pallet count for " + day + " must be >= 0");
            }
        });
        dailyPallets = Map.copyOf(dailyPallets);
    }
}
