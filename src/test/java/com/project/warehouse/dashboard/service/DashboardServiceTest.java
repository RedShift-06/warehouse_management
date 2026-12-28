package com.project.warehouse.dashboard.service;

import com.project.warehouse.dashboard.dto.DashboardKpis;
import com.project.warehouse.dashboard.port.DashboardDataPort;
import com.project.warehouse.dashboard.port.DashboardDataPort.ClientStock;
import com.project.warehouse.dashboard.port.DashboardDataPort.DailyFlow;
import com.project.warehouse.dashboard.port.DashboardDataPort.WaitingTruck;
import com.project.warehouse.dashboard.repository.AlertRepository;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.repository.ExitRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    @Mock
    private DashboardDataPort dataPort;

    @Mock
    private ExitRequestRepository exitRequestRepository;

    @Mock
    private AlertRepository alertRepository;

    private DashboardService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new DashboardService(dataPort, exitRequestRepository, alertRepository, clock);
    }

    @Test
    void kpisCombineAllSources() {
        when(dataPort.palletsInStock()).thenReturn(1450);
        when(dataPort.warehouseCapacity()).thenReturn(2000);
        when(dataPort.trucksExpected(TODAY)).thenReturn(25);
        when(dataPort.waitingTrucks()).thenReturn(List.of(
                new WaitingTruck(UUID.randomUUID(), "123 TU 4567", TODAY.atTime(9, 0))));
        when(exitRequestRepository.countByRequestedDateAndStatusNot(TODAY, ExitRequestStatus.CANCELLED)).thenReturn(8L);
        when(alertRepository.countByAcknowledgedFalse()).thenReturn(3L);

        DashboardKpis kpis = service.kpis();

        assertThat(kpis.palletsInStock()).isEqualTo(1450);
        assertThat(kpis.occupancyRate()).isEqualTo(new BigDecimal("72.5"));
        assertThat(kpis.trucksToday()).isEqualTo(25);
        assertThat(kpis.trucksWaiting()).isEqualTo(1);
        assertThat(kpis.exitsToday()).isEqualTo(8);
        assertThat(kpis.openAlerts()).isEqualTo(3);
    }

    @Test
    void occupancyIsZeroWhenNoCapacityIsKnown() {
        assertThat(DashboardService.occupancyRate(10, 0)).isEqualTo(new BigDecimal("0.0"));
    }

    @Test
    void occupancyIsRoundedToOneDecimal() {
        // 1 / 3 = 33.33..% -> 33.3
        assertThat(DashboardService.occupancyRate(1, 3)).isEqualTo(new BigDecimal("33.3"));
    }

    @Test
    void flowsFillDaysWithoutMovementWithZero() {
        LocalDate from = TODAY.minusDays(2);
        when(dataPort.dailyFlows(from, TODAY)).thenReturn(List.of(new DailyFlow(TODAY.minusDays(1), 12, 4)));

        List<DailyFlow> flows = service.dailyFlows(from, TODAY);

        assertThat(flows).containsExactly(
                new DailyFlow(TODAY.minusDays(2), 0, 0),
                new DailyFlow(TODAY.minusDays(1), 12, 4),
                new DailyFlow(TODAY, 0, 0));
    }

    @Test
    void flowsDefaultToTheLast30Days() {
        when(dataPort.dailyFlows(TODAY.minusDays(29), TODAY)).thenReturn(List.of());

        assertThat(service.dailyFlows(null, null)).hasSize(30);
    }

    @Test
    void flowsRefuseAnInvertedPeriod() {
        assertThatThrownBy(() -> service.dailyFlows(TODAY, TODAY.minusDays(1)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void flowsRefuseMoreThanAYear() {
        assertThatThrownBy(() -> service.dailyFlows(TODAY.minusDays(400), TODAY))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void stockPerClientIsSortedBiggestFirst() {
        when(dataPort.stockPerClient()).thenReturn(List.of(
                new ClientStock(UUID.randomUUID(), "Small", 10),
                new ClientStock(UUID.randomUUID(), "Big", 500)));

        assertThat(service.stockPerClient()).extracting(ClientStock::clientName).containsExactly("Big", "Small");
    }
}
