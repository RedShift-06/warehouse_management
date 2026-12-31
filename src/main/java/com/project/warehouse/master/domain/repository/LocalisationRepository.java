package com.project.warehouse.master.domain.repository;

import com.project.warehouse.master.domain.model.Localisation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalisationRepository extends JpaRepository<Localisation, Long> {
}
