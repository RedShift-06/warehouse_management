package com.project.warehouse.master.api.dto;

import com.project.warehouse.master.domain.model.Product;

public record ProductResponse(
        long id,
        String sku,
        String nom,
        String categorie,
        String uniteMesure,
        int seuilAlerte,
        Long clientId,
        String clientCode
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getNom(),
                product.getCategorie(),
                product.getUnite_mesure(),
                product.getSeuil_alerte(),
                product.getClient().getId(),
                product.getClient().getCode()
        );
    }
}