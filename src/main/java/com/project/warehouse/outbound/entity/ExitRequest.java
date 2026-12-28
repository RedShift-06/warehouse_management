package com.project.warehouse.outbound.entity;

import com.project.warehouse.database.stock.shared.BaseEntity; // TODO: change import when BaseEntity moves to common
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "exit_requests")
@Getter
@Setter
@NoArgsConstructor
public class ExitRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // ids for now, @ManyToOne later when the other modules are merged
    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "requested_date", nullable = false)
    private LocalDate requestedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExitRequestStatus status = ExitRequestStatus.CREATED;

    @Column(name = "appointment_id")
    private UUID appointmentId;

    @Column(name = "truck_id")
    private UUID truckId;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "exitRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExitRequestLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "exitRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PickingLine> pickingLines = new ArrayList<>();

    public void addLine(ExitRequestLine line) {
        line.setExitRequest(this);
        lines.add(line);
    }

    public void addPickingLine(PickingLine line) {
        line.setExitRequest(this);
        pickingLines.add(line);
    }
}
