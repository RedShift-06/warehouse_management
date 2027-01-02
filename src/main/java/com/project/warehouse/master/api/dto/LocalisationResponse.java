package com.project.warehouse.master.api.dto;

import com.project.warehouse.master.domain.model.Localisation;

public record LocalisationResponse(
        Long id,
        String code,
        String allee,
        String niveau,
        String status,
        Long zone_id,
        String zone_code
) {
    public static LocalisationResponse from(Localisation localisation) {
        return new LocalisationResponse(
                localisation.getId(),
                localisation.getCode(),
                localisation.getAllee(),
                localisation.getNiveau(),
                localisation.getStatut(),
                localisation.getZone().getId(),
                localisation.getZone().getCode()
        );
    }
}
