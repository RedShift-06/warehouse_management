package com.project.warehouse.billing.port;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// TODO: fake data until task 4 gives us daily pallet counts and IN/OUT totals
@Component
public class InMemoryBillingDataPort implements BillingDataPort {

    private record Key(UUID clientId, YearMonth month) {
    }

    private record MonthData(Map<LocalDate, Integer> dailyPallets, int palletsIn, int palletsOut) {
    }

    private final Map<Key, MonthData> data = new ConcurrentHashMap<>();

    public void setMonth(UUID clientId, YearMonth month, Map<LocalDate, Integer> dailyPallets,
                         int palletsIn, int palletsOut) {
        data.put(new Key(clientId, month), new MonthData(Map.copyOf(dailyPallets), palletsIn, palletsOut));
    }

    @Override
    public Map<LocalDate, Integer> dailyPallets(UUID clientId, YearMonth month) {
        MonthData d = data.get(new Key(clientId, month));
        return d == null ? Map.of() : d.dailyPallets();
    }

    @Override
    public int palletsIn(UUID clientId, YearMonth month) {
        MonthData d = data.get(new Key(clientId, month));
        return d == null ? 0 : d.palletsIn();
    }

    @Override
    public int palletsOut(UUID clientId, YearMonth month) {
        MonthData d = data.get(new Key(clientId, month));
        return d == null ? 0 : d.palletsOut();
    }
}
