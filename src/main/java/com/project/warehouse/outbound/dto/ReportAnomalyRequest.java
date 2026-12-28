package com.project.warehouse.outbound.dto;

// e.g. "palette introuvable" or "palette endommagee"
public record ReportAnomalyRequest(String reason) {
}
