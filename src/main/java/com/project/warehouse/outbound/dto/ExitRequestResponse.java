package com.project.warehouse.outbound.dto;

import com.project.warehouse.outbound.entity.ExitRequestStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ExitRequestResponse(
        UUID id,
        UUID clientId,
        LocalDate requestedDate,
        ExitRequestStatus status,
        UUID appointmentId,
        UUID truckId,
        String notes,
        List<LineResponse> lines,
        List<PickingLineResponse> pickingLines,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public record LineResponse(UUID id, UUID productId, int requestedPallets) {
    }

    public record PickingLineResponse(
            UUID id,
            UUID productId,
            UUID lotId,
            String lotNumber,
            String locationCode,
            LocalDate expiryDate,
            int pallets,
            boolean picked,
            String anomaly) {
    }
}
