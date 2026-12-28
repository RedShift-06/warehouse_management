package com.project.warehouse.billing.dto;

import java.util.List;
import java.util.UUID;

// result of "generate the statements of a month"
public record InvoiceGenerationResponse(
        int year,
        int month,
        List<InvoiceResponse> generated,
        List<UUID> alreadyBilled) {
}
