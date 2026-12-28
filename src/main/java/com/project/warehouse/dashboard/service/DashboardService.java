package com.project.warehouse.dashboard.service;

import com.project.warehouse.dashboard.dto.DashboardKpis;
import com.project.warehouse.dashboard.port.DashboardDataPort;
import com.project.warehouse.dashboard.port.DashboardDataPort.ClientStock;
import com.project.warehouse.dashboard.port.DashboardDataPort.DailyFlow;
import com.project.warehouse.dashboard.repository.AlertRepository;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import com.project.warehouse.outbound.exception.BusinessRuleException; // TODO: use common exceptions (task 1)
import com.project.warehouse.outbound.repository.ExitRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final int MAX_DAYS = 366;

    private final DashboardDataPort dataPort;
    private final ExitRequestRepository exitRequestRepository;
    private final AlertRepository alertRepository;
    private final Clock clock;

    @Autowired
    public DashboardService(DashboardDataPort dataPort, ExitRequestRepository exitRequestRepository,
                            AlertRepository alertRepository) {
        this(dataPort, exitRequestRepository, alertRepository, Clock.systemDefaultZone());
    }

    DashboardService(DashboardDataPort dataPort, ExitRequestRepository exitRequestRepository,
                     AlertRepository alertRepository, Clock clock) {
        this.dataPort = dataPort;
        this.exitRequestRepository = exitRequestRepository;
        this.alertRepository = alertRepository;
        this.clock = clock;
    }

    // BF-61
    @Transactional(readOnly = true)
    public DashboardKpis kpis() {
        LocalDate today = LocalDate.now(clock);
        int pallets = dataPort.palletsInStock();
        int capacity = dataPort.warehouseCapacity();
        return new DashboardKpis(
                pallets,
                capacity,
                occupancyRate(pallets, capacity),
                dataPort.trucksExpected(today),
                dataPort.waitingTrucks().size(),
                exitRequestRepository.countByRequestedDateAndStatusNot(today, ExitRequestStatus.CANCELLED),
                alertRepository.countByAcknowledgedFalse());
    }

    // BF-62: one point per day, days without movement = 0 (so the chart has no holes)
    public List<DailyFlow> dailyFlows(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new BusinessRuleException("La date de début doit être avant la date de fin");
        }
        if (ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            throw new BusinessRuleException("Période trop longue (max " + MAX_DAYS + " jours)");
        }

        Map<LocalDate, DailyFlow> byDay = dataPort.dailyFlows(start, end).stream()
                .collect(Collectors.toMap(DailyFlow::day, Function.identity(), (a, b) -> a));
        List<DailyFlow> result = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            result.add(byDay.getOrDefault(d, new DailyFlow(d, 0, 0)));
        }
        return result;
    }

    // BF-62: biggest clients first
    public List<ClientStock> stockPerClient() {
        return dataPort.stockPerClient().stream()
                .sorted(Comparator.comparingInt(ClientStock::pallets).reversed())
                .toList();
    }

    static BigDecimal occupancyRate(int pallets, int capacity) {
        if (capacity <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(pallets * 100L)
                .divide(BigDecimal.valueOf(capacity), 1, RoundingMode.HALF_UP);
    }
}
