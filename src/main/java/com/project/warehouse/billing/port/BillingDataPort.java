package com.project.warehouse.billing.port;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;

// what billing needs from the stock module (task 4)
public interface BillingDataPort {

    // pallets in stock at the end of each day of the month
    Map<LocalDate, Integer> dailyPallets(UUID clientId, YearMonth month);

    int palletsIn(UUID clientId, YearMonth month);

    int palletsOut(UUID clientId, YearMonth month);
}
