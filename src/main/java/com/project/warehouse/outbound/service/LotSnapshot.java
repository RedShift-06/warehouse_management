package com.project.warehouse.outbound.service;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

// lot data we get from the stock module (task 4)
public record LotSnapshot(
        UUID lotId,
        String lotNumber,
        LocalDate expiryDate,
        int availablePallets,
        String locationCode) {

    public LotSnapshot {
        Objects.requireNonNull(lotId, "lotId");
        Objects.requireNonNull(lotNumber, "lotNumber");
        Objects.requireNonNull(expiryDate, "expiryDate");
        if (availablePallets < 0) {
            throw new IllegalArgumentException("availablePallets must be >= 0");
        }
    }
}
