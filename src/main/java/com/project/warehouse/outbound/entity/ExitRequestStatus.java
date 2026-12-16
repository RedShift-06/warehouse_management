package com.project.warehouse.outbound.entity;

import java.util.Set;

public enum ExitRequestStatus {
    CREATED,
    VALIDATED,
    PREPARING,
    READY,
    SHIPPED,
    CANCELLED;

    // allowed next statuses, cancel is possible until shipped
    public Set<ExitRequestStatus> nextStatuses() {
        return switch (this) {
            case CREATED -> Set.of(VALIDATED, CANCELLED);
            case VALIDATED -> Set.of(PREPARING, CANCELLED);
            case PREPARING -> Set.of(READY, CANCELLED);
            case READY -> Set.of(SHIPPED, CANCELLED);
            case SHIPPED, CANCELLED -> Set.of();
        };
    }

    public boolean canTransitionTo(ExitRequestStatus target) {
        return target != null && nextStatuses().contains(target);
    }

    public boolean isFinal() {
        return nextStatuses().isEmpty();
    }
}
