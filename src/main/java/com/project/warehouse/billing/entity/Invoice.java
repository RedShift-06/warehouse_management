package com.project.warehouse.billing.entity;

import com.project.warehouse.database.stock.shared.BaseEntity; // TODO: change import when BaseEntity moves to common
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// monthly statement (releve mensuel), one per client per month
@Entity
@Table(name = "invoices",
        uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "period_year", "period_month"}))
@Getter
@Setter
@NoArgsConstructor
public class Invoice extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    @Column(name = "period_month", nullable = false)
    private int periodMonth;

    @Column(name = "pallet_days", nullable = false)
    private int palletDays;

    @Column(name = "pallets_in", nullable = false)
    private int palletsIn;

    @Column(name = "pallets_out", nullable = false)
    private int palletsOut;

    @Column(name = "storage_total", nullable = false, precision = 14, scale = 3)
    private BigDecimal storageTotal;

    @Column(name = "handling_total", nullable = false, precision = 14, scale = 3)
    private BigDecimal handlingTotal;

    @Column(name = "grand_total", nullable = false, precision = 14, scale = 3)
    private BigDecimal grandTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InvoiceStatus status = InvoiceStatus.UNPAID;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceLine> lines = new ArrayList<>();

    public void addLine(InvoiceLine line) {
        line.setInvoice(this);
        lines.add(line);
    }
}
