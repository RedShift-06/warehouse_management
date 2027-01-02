package com.project.warehouse.master.application.service;

import com.project.warehouse.master.api.dto.ProductRequest;
import com.project.warehouse.master.api.dto.ProductResponse;
import com.project.warehouse.master.application.exception.ConflictException;
import com.project.warehouse.master.application.exception.ResourceNotFoundException;
import com.project.warehouse.master.domain.model.Client;
import com.project.warehouse.master.domain.model.Product;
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
public class ProductService {

    private final ProductRepository productRepository;
    private final ClientRepository clientRepository;

    public Page<ProductResponse> findAll(Pageable pageable) {
        return productRepository.findAll(pageable).map(ProductResponse::from);
    }

    public ProductResponse findById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : id=" + id));
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("SKU déjà utilisé : " + sku);
        }
        Client client = findClientOrThrow(request.clientId());

        Product product = new Product();
        product.setSku(sku);
        product.setNom(request.nom().trim());
        product.setCategorie(trimOrNull(request.categorie()));
        product.setUnite_mesure(request.uniteMesure().trim());
        product.setSeuil_alerte(request.seuilAlerte() != null ? request.seuilAlerte() : 0);
        product.setClient(client);

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : id=" + id));

        String sku = request.sku().trim();
        if (!product.getSku().equalsIgnoreCase(sku) && productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("SKU déjà utilisé : " + sku);
        }
        Client client = findClientOrThrow(request.clientId());

        product.setSku(sku);
        product.setNom(request.nom().trim());
        product.setCategorie(trimOrNull(request.categorie()));
        product.setUnite_mesure(request.uniteMesure().trim());
        product.setSeuil_alerte(request.seuilAlerte() != null ? request.seuilAlerte() : 0);
        product.setClient(client);

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Produit introuvable : id=" + id);
        }
        productRepository.deleteById(id);
    }

    private Client findClientOrThrow(Long clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable : id=" + clientId));
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}