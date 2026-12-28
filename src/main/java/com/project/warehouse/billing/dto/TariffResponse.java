package com.project.warehouse.billing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TariffResponse(
        UUID id,
        UUID clientId,
        BigDecimal storageRate,
        BigDecimal handlingRate,
        LocalDate validFrom) {
}
