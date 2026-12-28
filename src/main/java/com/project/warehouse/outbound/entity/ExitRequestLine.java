package com.project.warehouse.outbound.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "exit_request_lines")
@Getter
@Setter
@NoArgsConstructor
public class ExitRequestLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exit_request_id", nullable = false)
    private ExitRequest exitRequest;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "requested_pallets", nullable = false)
    private int requestedPallets;

    public ExitRequestLine(UUID productId, int requestedPallets) {
        this.productId = productId;
        this.requestedPallets = requestedPallets;
    }
}
