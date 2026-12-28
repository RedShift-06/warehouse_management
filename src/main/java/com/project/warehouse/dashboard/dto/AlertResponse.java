package com.project.warehouse.dashboard.dto;

import com.project.warehouse.dashboard.entity.AlertSeverity;
import com.project.warehouse.dashboard.entity.AlertType;

import java.time.LocalDateTime;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        AlertType type,
        AlertSeverity severity,
        String message,
        UUID referenceId,
        LocalDateTime createdAt,
        boolean acknowledged,
        LocalDateTime acknowledgedAt) {
}
