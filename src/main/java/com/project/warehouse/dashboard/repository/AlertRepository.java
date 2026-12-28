package com.project.warehouse.dashboard.repository;

import com.project.warehouse.dashboard.entity.Alert;
import com.project.warehouse.dashboard.entity.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    // used to avoid creating the same alert every day
    boolean existsByTypeAndReferenceIdAndAcknowledgedFalse(AlertType type, UUID referenceId);

    List<Alert> findByAcknowledgedOrderByCreatedAtDesc(boolean acknowledged);

    List<Alert> findAllByOrderByCreatedAtDesc();

    long countByAcknowledgedFalse();
}
