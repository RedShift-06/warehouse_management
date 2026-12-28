package com.project.warehouse.billing.service;

import com.project.warehouse.billing.service.BillingLine.BillingLineType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

// storage = pallet-days * storage rate
// handling = (pallets in + pallets out) * handling rate
@Component
public class BillingCalculator {

    static final int SCALE = 3; // millimes
    static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    public BillingResult calculate(BillingInput input) {
        Objects.requireNonNull(input, "input");
        TariffSnapshot tariff = input.tariff();

        int palletDays = input.dailyPallets().values().stream().mapToInt(Integer::intValue).sum();

        BillingLine storage = line(BillingLineType.STORAGE,
                "Stockage (palettes-jours)", palletDays, tariff.storageRatePerPalletDay());
        BillingLine handlingIn = line(BillingLineType.HANDLING_IN,
                "Manutention entrées (palettes)", input.palletsIn(), tariff.handlingRatePerPallet());
        BillingLine handlingOut = line(BillingLineType.HANDLING_OUT,
                "Manutention sorties (palettes)", input.palletsOut(), tariff.handlingRatePerPallet());

        // totals are computed from the rounded lines so they always match
        BigDecimal storageTotal = storage.amount();
        BigDecimal handlingTotal = handlingIn.amount().add(handlingOut.amount());
        BigDecimal grandTotal = storageTotal.add(handlingTotal);

        return new BillingResult(input.period(), palletDays,
                storageTotal, handlingTotal, grandTotal,
                List.of(storage, handlingIn, handlingOut));
    }

    private static BillingLine line(BillingLineType type, String description, int quantity, BigDecimal rate) {
        BigDecimal amount = rate.multiply(BigDecimal.valueOf(quantity)).setScale(SCALE, ROUNDING);
        return new BillingLine(type, description, quantity, rate, amount);
    }
}
