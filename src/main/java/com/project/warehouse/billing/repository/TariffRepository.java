package com.project.warehouse.billing.repository;

import com.project.warehouse.billing.entity.Tariff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TariffRepository extends JpaRepository<Tariff, UUID> {

    // the tariff in force on that date = the latest one that already started
    Optional<Tariff> findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(UUID clientId, LocalDate date);

    List<Tariff> findByClientIdOrderByValidFromDesc(UUID clientId);

    boolean existsByClientIdAndValidFrom(UUID clientId, LocalDate validFrom);

    @Query("select distinct t.clientId from Tariff t where t.validFrom <= :date")
    List<UUID> findClientIdsWithTariffOn(@Param("date") LocalDate date);
}
