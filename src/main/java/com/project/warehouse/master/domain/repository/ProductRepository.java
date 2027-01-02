package com.project.warehouse.master.domain.repository;

import com.project.warehouse.master.domain.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsByClientId(Long client_id);
}

