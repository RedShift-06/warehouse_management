package com.project.warehouse.master.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LocalisationRequest(
        @NotBlank @Size(max = 60) String code,
        @Size(max = 180) String description,
        @NotNull Long zone_id
) {}




