package com.project.warehouse.dashboard.service;

import com.project.warehouse.dashboard.config.AlertProperties;
import com.project.warehouse.dashboard.dto.AlertResponse;
import com.project.warehouse.dashboard.entity.Alert;
import com.project.warehouse.dashboard.entity.AlertSeverity;
import com.project.warehouse.dashboard.entity.AlertType;
import com.project.warehouse.dashboard.port.DashboardDataPort;
import com.project.warehouse.dashboard.port.DashboardDataPort.ExpiringLot;
import com.project.warehouse.dashboard.port.DashboardDataPort.ProductStock;
import com.project.warehouse.dashboard.port.DashboardDataPort.WaitingTruck;
import com.project.warehouse.dashboard.repository.AlertRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException; // TODO: use common exceptions (task 1)
import com.project.warehouse.outbound.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class AlertService {

    private final AlertRepository repository;
    private final DashboardDataPort dataPort;
    private final AlertProperties properties;
    private final Clock clock;

    @Autowired
    public AlertService(AlertRepository repository, DashboardDataPort dataPort, AlertProperties properties) {
        this(repository, dataPort, properties, Clock.systemDefaultZone());
    }

    AlertService(AlertRepository repository, DashboardDataPort dataPort, AlertProperties properties, Clock clock) {
        this.repository = repository;
        this.dataPort = dataPort;
        this.properties = properties;
        this.clock = clock;
    }

    // BF-63: stock of a product under its threshold
    @Transactional
    public int checkLowStock() {
        int created = 0;
        for (ProductStock p : dataPort.productStocks()) {
            int threshold = p.alertThreshold() != null ? p.alertThreshold() : properties.lowStockPallets();
            if (p.pallets() < threshold) {
                AlertSeverity severity = p.pallets() == 0 ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
                String message = "Stock bas : " + p.productName() + " (" + p.pallets()
                        + " palettes, seuil " + threshold + ")";
                created += create(AlertType.LOW_STOCK, severity, message, p.productId());
            }
        }
        return created;
    }

    // BF-64: lots expiring within N days (or already expired)
    @Transactional
    public int checkExpiringLots() {
        LocalDate today = LocalDate.now(clock);
        int created = 0;
        for (ExpiringLot lot : dataPort.lotsExpiringBefore(today.plusDays(properties.expiryDays()))) {
            long days = ChronoUnit.DAYS.between(today, lot.expiryDate());
            AlertSeverity severity = days <= 7 ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
            String message = days < 0
                    ? "Lot " + lot.lotNumber() + " expiré depuis le " + lot.expiryDate() + " (" + lot.pallets() + " palettes)"
                    : "Lot " + lot.lotNumber() + " expire le " + lot.expiryDate()
                    + " (dans " + days + " jours, " + lot.pallets() + " palettes)";
            created += create(AlertType.LOT_EXPIRING, severity, message, lot.lotId());
        }
        return created;
    }

    // BF-65: truck waiting more than N minutes
    @Transactional
    public int checkWaitingTrucks() {
        LocalDateTime now = LocalDateTime.now(clock);
        int limit = properties.truckWaitMinutes();
        int created = 0;
        for (WaitingTruck truck : dataPort.waitingTrucks()) {
            long minutes = Duration.between(truck.checkedInAt(), now).toMinutes();
            if (minutes > limit) {
                AlertSeverity severity = minutes >= 2L * limit ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
                String message = "Camion " + truck.plateNumber() + " attend depuis " + minutes + " min";
                created += create(AlertType.TRUCK_WAITING, severity, message, truck.truckId());
            }
        }
        return created;
    }

    @Transactional
    public int runAllChecks() {
        return checkLowStock() + checkExpiringLots() + checkWaitingTrucks();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> list(Boolean acknowledged) {
        List<Alert> alerts = acknowledged == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByAcknowledgedOrderByCreatedAtDesc(acknowledged);
        return alerts.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AlertResponse acknowledge(UUID id) {
        Alert alert = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Alerte introuvable : " + id));
        if (alert.isAcknowledged()) {
            throw new BusinessRuleException("Alerte déjà traitée");
        }
        alert.setAcknowledged(true);
        alert.setAcknowledgedAt(LocalDateTime.now(clock));
        return toResponse(alert);
    }

    // no new alert while the same one is still open
    private int create(AlertType type, AlertSeverity severity, String message, UUID referenceId) {
        if (repository.existsByTypeAndReferenceIdAndAcknowledgedFalse(type, referenceId)) {
            return 0;
        }
        Alert alert = new Alert();
        alert.setType(type);
        alert.setSeverity(severity);
        alert.setMessage(message);
        alert.setReferenceId(referenceId);
        repository.save(alert);
        return 1;
    }

    private AlertResponse toResponse(Alert a) {
        return new AlertResponse(a.getId(), a.getType(), a.getSeverity(), a.getMessage(), a.getReferenceId(),
                a.getCreatedAt(), a.isAcknowledged(), a.getAcknowledgedAt());
    }
}
