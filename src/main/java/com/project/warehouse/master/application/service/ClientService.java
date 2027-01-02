package com.project.warehouse.master.application.service;

import com.project.warehouse.master.api.dto.ClientRequest;
import com.project.warehouse.master.api.dto.ClientResponse;
import com.project.warehouse.master.application.exception.ConflictException;
import com.project.warehouse.master.application.exception.ResourceNotFoundException;
import com.project.warehouse.master.domain.model.Client;
import com.project.warehouse.master.domain.repository.ClientRepository;
import com.project.warehouse.master.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository clientRepository;
    private final ProductRepository productRepository;

    public Page<ClientResponse> findAll(Pageable pageable) {
        return clientRepository.findAll(pageable).map(ClientResponse::from);
    }

    public ClientResponse findById(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable : id=" + id));
        return ClientResponse.from(client);
    }

    @Transactional
    public ClientResponse create(ClientRequest request) {
        String code = request.code().trim();
        if (clientRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code client déjà utilisé : " + code);
        }
        Client client = new Client();
        client.setCode(code);
        client.setNom(request.name().trim());
        client.setEmail(request.email() != null ? request.email().trim() : null);
        client.setTel(request.tel() != null ? request.tel().trim() : null);
        return ClientResponse.from(clientRepository.save(client));
    }


    @Transactional
    public ClientResponse update(Long id, ClientRequest request) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable : id=" + id));

        String code = request.code().trim();
        if (!client.getCode().equalsIgnoreCase(code) && clientRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code client déjà utilisé : " + code);
        }
        client.setCode(code);
        client.setNom(request.name().trim());
        client.setEmail(request.email() != null ? request.email().trim() : null);
        client.setTel(request.tel() != null ? request.tel().trim() : null);
        return ClientResponse.from(clientRepository.save(client));
    }

    @Transactional
    public void delete(Long id) {
        if (!clientRepository.existsById(id)) {
            throw new ResourceNotFoundException("Client introuvable : id=" + id);
        }
        if (productRepository.existsByClientId(id)) {
            throw new ConflictException("Impossible de supprimer le client id=" + id + " : des produits y sont rattachés");
        }
        clientRepository.deleteById(id);
    }
}