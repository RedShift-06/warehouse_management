package com.project.warehouse.outbound.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// FEFO: we take the lots that expire first
@Component
public class FefoPicker {

    // same expiry date -> sort by lot number
    private static final Comparator<LotSnapshot> FEFO_ORDER =
            Comparator.comparing(LotSnapshot::expiryDate)
                    .thenComparing(LotSnapshot::lotNumber);

    public PickResult pick(List<LotSnapshot> lots, int requestedPallets, LocalDate today) {
        Objects.requireNonNull(lots, "lots");
        Objects.requireNonNull(today, "today");
        if (requestedPallets <= 0) {
            throw new IllegalArgumentException("requestedPallets must be > 0");
        }

        // lots expiring today are considered expired
        List<LotSnapshot> usable = lots.stream()
                .filter(lot -> lot.expiryDate().isAfter(today))
                .filter(lot -> lot.availablePallets() > 0)
                .sorted(FEFO_ORDER)
                .toList();

        int available = usable.stream().mapToInt(LotSnapshot::availablePallets).sum();
        if (available < requestedPallets) {
            return new PickResult.Insufficient(requestedPallets, available);
        }

        List<PickSuggestion> lines = new ArrayList<>();
        int remaining = requestedPallets;
        for (LotSnapshot lot : usable) {
            if (remaining == 0) {
                break;
            }
            int taken = Math.min(remaining, lot.availablePallets());
            lines.add(new PickSuggestion(
                    lot.lotId(), lot.lotNumber(), lot.locationCode(), lot.expiryDate(), taken));
            remaining -= taken;
        }
        return new PickResult.Success(lines);
    }
}
