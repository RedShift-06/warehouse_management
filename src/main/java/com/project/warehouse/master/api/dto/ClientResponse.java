package com.project.warehouse.master.api.dto;

import com.project.warehouse.master.domain.model.Client;

public record ClientResponse(
        Long id,
        String code,
        String name,
        String email,
        String tel
) {
    public static ClientResponse from(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getCode(),
                client.getNom(),
                client.getEmail(),
                client.getTelephone()
        );
    }
}