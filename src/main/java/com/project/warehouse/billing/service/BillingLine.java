package com.project.warehouse.billing.service;

import java.math.BigDecimal;

// quantity = pallet-days for storage, pallets for handling
public record BillingLine(
        BillingLineType type,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal amount) {

    public enum BillingLineType {
        STORAGE,
        HANDLING_IN,
        HANDLING_OUT
    }
}
