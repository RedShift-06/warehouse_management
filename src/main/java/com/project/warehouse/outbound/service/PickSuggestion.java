package com.project.warehouse.outbound.service;

import java.time.LocalDate;
import java.util.UUID;

public record PickSuggestion(
        UUID lotId,
        String lotNumber,
        String locationCode,
        LocalDate expiryDate,
        int pallets) {
}
