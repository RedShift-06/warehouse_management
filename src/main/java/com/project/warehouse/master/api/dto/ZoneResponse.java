package com.project.warehouse.master.api.dto;

import com.project.warehouse.master.domain.model.Zone;

public record ZoneResponse(
        Long id,
        String code,
        String name,
        Integer capacityPalettes
) {
    public static ZoneResponse from(Zone zone) {
        return new ZoneResponse(
                zone.getId(),
                zone.getCode(),
                zone.getNom(),
                zone.getCapacityPalettes()
        );
    }
}