package com.project.warehouse.dashboard.controller;

import com.project.warehouse.dashboard.dto.AlertResponse;
import com.project.warehouse.dashboard.service.AlertService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// TODO: @PreAuthorize (manager, admin) when security is ready
@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService service;

    public AlertController(AlertService service) {
        this.service = service;
    }

    // ?acknowledged=false -> open alerts only
    @GetMapping
    public List<AlertResponse> list(@RequestParam(required = false) Boolean acknowledged) {
        return service.list(acknowledged);
    }

    @PostMapping("/{id}/acknowledge")
    public AlertResponse acknowledge(@PathVariable UUID id) {
        return service.acknowledge(id);
    }

    // run the checks now (useful for the demo, normally done by the scheduler)
    @PostMapping("/run")
    public int runChecks() {
        return service.runAllChecks();
    }
}
