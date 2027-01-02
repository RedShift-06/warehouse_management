package com.project.warehouse.master.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ZoneRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull @PositiveOrZero Integer capacityPalettes
) {}
