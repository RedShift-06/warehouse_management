package com.project.warehouse.billing.repository;

import com.project.warehouse.billing.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    List<Invoice> findByClientIdOrderByPeriodYearDescPeriodMonthDesc(UUID clientId);

    List<Invoice> findByPeriodYearAndPeriodMonth(int periodYear, int periodMonth);

    boolean existsByClientIdAndPeriodYearAndPeriodMonth(UUID clientId, int periodYear, int periodMonth);
}
