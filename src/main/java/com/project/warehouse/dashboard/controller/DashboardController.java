package com.project.warehouse.dashboard.controller;

import com.project.warehouse.dashboard.dto.DashboardKpis;
import com.project.warehouse.dashboard.port.DashboardDataPort.ClientStock;
import com.project.warehouse.dashboard.port.DashboardDataPort.DailyFlow;
import com.project.warehouse.dashboard.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

// TODO: @PreAuthorize (manager, admin) when security is ready
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/kpis")
    public DashboardKpis kpis() {
        return service.kpis();
    }

    // default: last 30 days
    @GetMapping("/flows")
    public List<DailyFlow> flows(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.dailyFlows(from, to);
    }

    @GetMapping("/stock-per-client")
    public List<ClientStock> stockPerClient() {
        return service.stockPerClient();
    }
}
