package com.project.warehouse.outbound.repository;

import com.project.warehouse.outbound.entity.ExitRequest;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ExitRequestRepository extends JpaRepository<ExitRequest, UUID> {

    List<ExitRequest> findAllByOrderByRequestedDateDesc();

    List<ExitRequest> findByClientIdOrderByRequestedDateDesc(UUID clientId);

    List<ExitRequest> findByStatusOrderByRequestedDateDesc(ExitRequestStatus status);

    List<ExitRequest> findByClientIdAndStatusOrderByRequestedDateDesc(UUID clientId, ExitRequestStatus status);

    // for the dashboard: exits planned on a day, cancelled ones excluded
    long countByRequestedDateAndStatusNot(LocalDate requestedDate, ExitRequestStatus status);
}
