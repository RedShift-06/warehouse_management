package com.project.warehouse.master.domain.repository;

import com.project.warehouse.master.domain.model.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZoneRepository extends JpaRepository<Zone, Long>{
    boolean existsByCodeIgnoreCase(String code);
}
