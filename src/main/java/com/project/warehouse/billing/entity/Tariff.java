package com.project.warehouse.billing.entity;

import com.project.warehouse.database.stock.shared.BaseEntity; // TODO: change import when BaseEntity moves to common
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// BF-09: a client's prices, a new row when the price changes
@Entity
@Table(name = "tariffs",
        uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "valid_from"}))
@Getter
@Setter
@NoArgsConstructor
public class Tariff extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    // TND per pallet per day
    @Column(name = "storage_rate", nullable = false, precision = 12, scale = 3)
    private BigDecimal storageRate;

    // TND per pallet in or out
    @Column(name = "handling_rate", nullable = false, precision = 12, scale = 3)
    private BigDecimal handlingRate;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;
}
