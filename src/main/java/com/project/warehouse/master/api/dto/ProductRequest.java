package com.project.warehouse.master.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank @Size(max = 80) String sku,
        @NotBlank @Size(max = 150) String nom,
        @Size(max = 80) String categorie,
        @NotBlank @Size(max = 30) String uniteMesure,
        @PositiveOrZero Integer seuilAlerte,
        @NotNull Long clientId
) {}