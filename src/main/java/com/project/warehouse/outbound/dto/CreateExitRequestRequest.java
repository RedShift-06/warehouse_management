package com.project.warehouse.outbound.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// TODO: add @NotNull / @Valid when the validation starter is in the pom
public record CreateExitRequestRequest(
        UUID clientId,
        LocalDate requestedDate,
        String notes,
        List<LineRequest> lines) {

    public record LineRequest(UUID productId, int requestedPallets) {
    }
}
