package com.project.warehouse.billing.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record BillingResult(
        YearMonth period,
        int palletDays,
        BigDecimal storageTotal,
        BigDecimal handlingTotal,
        BigDecimal grandTotal,
        List<BillingLine> lines) {

    public BillingResult {
        lines = List.copyOf(lines);
    }
}
