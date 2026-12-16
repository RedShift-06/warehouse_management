package com.project.warehouse.billing.service;

import java.math.BigDecimal;
import java.util.Objects;

// rates in TND
public record TariffSnapshot(BigDecimal storageRatePerPalletDay, BigDecimal handlingRatePerPallet) {

    public TariffSnapshot {
        Objects.requireNonNull(storageRatePerPalletDay, "storageRatePerPalletDay");
        Objects.requireNonNull(handlingRatePerPallet, "handlingRatePerPallet");
        if (storageRatePerPalletDay.signum() < 0 || handlingRatePerPallet.signum() < 0) {
            throw new IllegalArgumentException("Rates must be >= 0");
        }
    }
}
