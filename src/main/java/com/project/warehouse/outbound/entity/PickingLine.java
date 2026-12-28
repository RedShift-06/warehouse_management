package com.project.warehouse.outbound.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

// one line of the picking list (liste de preparation)
@Entity
@Table(name = "picking_lines")
@Getter
@Setter
@NoArgsConstructor
public class PickingLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exit_request_id", nullable = false)
    private ExitRequest exitRequest;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "lot_id", nullable = false)
    private UUID lotId;

    @Column(name = "lot_number", nullable = false, length = 60)
    private String lotNumber;

    @Column(name = "location_code", length = 30)
    private String locationCode;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private int pallets;

    @Column(nullable = false)
    private boolean picked = false;

    // palette introuvable / endommagee (BF-52)
    @Column(length = 255)
    private String anomaly;
}
