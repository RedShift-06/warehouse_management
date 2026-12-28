package com.project.warehouse.dashboard.service;

import com.project.warehouse.dashboard.config.AlertProperties;
import com.project.warehouse.dashboard.entity.Alert;
import com.project.warehouse.dashboard.entity.AlertSeverity;
import com.project.warehouse.dashboard.entity.AlertType;
import com.project.warehouse.dashboard.port.DashboardDataPort;
import com.project.warehouse.dashboard.port.DashboardDataPort.ExpiringLot;
import com.project.warehouse.dashboard.port.DashboardDataPort.ProductStock;
import com.project.warehouse.dashboard.port.DashboardDataPort.WaitingTruck;
import com.project.warehouse.dashboard.repository.AlertRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    @Mock
    private AlertRepository repository;

    @Mock
    private DashboardDataPort dataPort;

    private AlertService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        // thresholds: 5 pallets, 30 days, 60 minutes
        service = new AlertService(repository, dataPort, new AlertProperties(5, 30, 60), clock);
    }

    private Alert savedAlert() {
        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    // ---------- low stock (BF-63) ----------

    @Test
    void lowStockUnderDefaultThresholdCreatesAWarning() {
        UUID product = UUID.randomUUID();
        when(dataPort.productStocks()).thenReturn(List.of(
                new ProductStock(UUID.randomUUID(), product, "Eau 1.5L", 3, null)));

        assertThat(service.checkLowStock()).isEqualTo(1);

        Alert alert = savedAlert();
        assertThat(alert.getType()).isEqualTo(AlertType.LOW_STOCK);
        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.WARNING);
        assertThat(alert.getReferenceId()).isEqualTo(product);
        assertThat(alert.getMessage()).contains("Eau 1.5L").contains("seuil 5");
    }

    @Test
    void emptyStockIsCritical() {
        when(dataPort.productStocks()).thenReturn(List.of(
                new ProductStock(UUID.randomUUID(), UUID.randomUUID(), "Soda", 0, null)));

        service.checkLowStock();

        assertThat(savedAlert().getSeverity()).isEqualTo(AlertSeverity.CRITICAL);
    }

    @Test
    void stockAtOrAboveThresholdCreatesNothing() {
        when(dataPort.productStocks()).thenReturn(List.of(
                new ProductStock(UUID.randomUUID(), UUID.randomUUID(), "Eau", 5, null)));

        assertThat(service.checkLowStock()).isZero();
        verify(repository, never()).save(any());
    }

    @Test
    void productThresholdWinsOverDefault() {
        // 8 pallets is fine for the default (5) but not for this product (10)
        when(dataPort.productStocks()).thenReturn(List.of(
                new ProductStock(UUID.randomUUID(), UUID.randomUUID(), "Eau 0.5L", 8, 10)));

        assertThat(service.checkLowStock()).isEqualTo(1);
    }

    @Test
    void noDuplicateWhileTheSameAlertIsOpen() {
        UUID product = UUID.randomUUID();
        when(dataPort.productStocks()).thenReturn(List.of(new ProductStock(UUID.randomUUID(), product, "Eau", 1, null)));
        when(repository.existsByTypeAndReferenceIdAndAcknowledgedFalse(AlertType.LOW_STOCK, product)).thenReturn(true);

        assertThat(service.checkLowStock()).isZero();
        verify(repository, never()).save(any());
    }

    // ---------- expiring lots (BF-64) ----------

    @Test
    void lotExpiringIn20DaysIsAWarning() {
        when(dataPort.lotsExpiringBefore(TODAY.plusDays(30))).thenReturn(List.of(
                new ExpiringLot(UUID.randomUUID(), "LOT-7", UUID.randomUUID(), TODAY.plusDays(20), 12)));

        service.checkExpiringLots();

        Alert alert = savedAlert();
        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.WARNING);
        assertThat(alert.getMessage()).contains("LOT-7").contains("dans 20 jours");
    }

    @Test
    void lotExpiringWithinAWeekIsCritical() {
        when(dataPort.lotsExpiringBefore(TODAY.plusDays(30))).thenReturn(List.of(
                new ExpiringLot(UUID.randomUUID(), "LOT-8", UUID.randomUUID(), TODAY.plusDays(3), 4)));

        service.checkExpiringLots();

        assertThat(savedAlert().getSeverity()).isEqualTo(AlertSeverity.CRITICAL);
    }

    @Test
    void alreadyExpiredLotSaysExpired() {
        when(dataPort.lotsExpiringBefore(TODAY.plusDays(30))).thenReturn(List.of(
                new ExpiringLot(UUID.randomUUID(), "LOT-9", UUID.randomUUID(), TODAY.minusDays(2), 4)));

        service.checkExpiringLots();

        assertThat(savedAlert().getMessage()).contains("expiré depuis");
    }

    // ---------- trucks waiting (BF-65) ----------

    @Test
    void truckWaitingMoreThanTheLimitCreatesAnAlert() {
        when(dataPort.waitingTrucks()).thenReturn(List.of(
                new WaitingTruck(UUID.randomUUID(), "123 TU 4567", NOW.minusMinutes(75))));

        assertThat(service.checkWaitingTrucks()).isEqualTo(1);

        Alert alert = savedAlert();
        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.WARNING);
        assertThat(alert.getMessage()).contains("123 TU 4567").contains("75 min");
    }

    @Test
    void truckWaitingTwiceTheLimitIsCritical() {
        when(dataPort.waitingTrucks()).thenReturn(List.of(
                new WaitingTruck(UUID.randomUUID(), "200 TU 1", NOW.minusMinutes(130))));

        service.checkWaitingTrucks();

        assertThat(savedAlert().getSeverity()).isEqualTo(AlertSeverity.CRITICAL);
    }

    @Test
    void truckUnderTheLimitCreatesNothing() {
        when(dataPort.waitingTrucks()).thenReturn(List.of(
                new WaitingTruck(UUID.randomUUID(), "200 TU 1", NOW.minusMinutes(30))));

        assertThat(service.checkWaitingTrucks()).isZero();
    }

    // ---------- acknowledge ----------

    @Test
    void acknowledgeClosesTheAlert() {
        Alert alert = new Alert();
        alert.setId(UUID.randomUUID());
        when(repository.findById(alert.getId())).thenReturn(Optional.of(alert));

        assertThat(service.acknowledge(alert.getId()).acknowledged()).isTrue();
        assertThat(alert.getAcknowledgedAt()).isEqualTo(NOW);
    }

    @Test
    void cannotAcknowledgeTwice() {
        Alert alert = new Alert();
        alert.setId(UUID.randomUUID());
        alert.setAcknowledged(true);
        when(repository.findById(alert.getId())).thenReturn(Optional.of(alert));

        assertThatThrownBy(() -> service.acknowledge(alert.getId())).isInstanceOf(BusinessRuleException.class);
    }
}
