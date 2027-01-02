package com.project.warehouse.master.domain.repository;

import com.project.warehouse.master.domain.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long>{
    boolean existsByCodeIgnoreCase(String code);
}
