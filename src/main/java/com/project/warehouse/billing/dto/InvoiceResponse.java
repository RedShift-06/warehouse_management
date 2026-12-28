package com.project.warehouse.billing.dto;

import com.project.warehouse.billing.entity.InvoiceStatus;
import com.project.warehouse.billing.service.BillingLine.BillingLineType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        UUID clientId,
        int periodYear,
        int periodMonth,
        int palletDays,
        int palletsIn,
        int palletsOut,
        BigDecimal storageTotal,
        BigDecimal handlingTotal,
        BigDecimal grandTotal,
        InvoiceStatus status,
        LocalDateTime paidAt,
        LocalDateTime createdAt,
        List<LineResponse> lines) {

    public record LineResponse(
            BillingLineType type,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal amount) {
    }
}
