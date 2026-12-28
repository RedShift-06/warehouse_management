package com.project.warehouse.outbound.controller;

import com.project.warehouse.outbound.dto.CreateExitRequestRequest;
import com.project.warehouse.outbound.dto.ExitRequestResponse;
import com.project.warehouse.outbound.dto.LinkAppointmentRequest;
import com.project.warehouse.outbound.dto.ReportAnomalyRequest;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import com.project.warehouse.outbound.service.ExitRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// TODO: add @PreAuthorize with the roles when security is ready (task 1)
@RestController
@RequestMapping("/api/v1/exit-requests")
public class ExitRequestController {

    private final ExitRequestService service;

    public ExitRequestController(ExitRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExitRequestResponse create(@RequestBody CreateExitRequestRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<ExitRequestResponse> list(@RequestParam(required = false) UUID clientId,
                                          @RequestParam(required = false) ExitRequestStatus status) {
        return service.list(clientId, status);
    }

    @GetMapping("/{id}")
    public ExitRequestResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/validate")
    public ExitRequestResponse validate(@PathVariable UUID id) {
        return service.validate(id);
    }

    @PostMapping("/{id}/start-preparation")
    public ExitRequestResponse startPreparation(@PathVariable UUID id) {
        return service.startPreparation(id);
    }

    @PostMapping("/{id}/ready")
    public ExitRequestResponse markReady(@PathVariable UUID id) {
        return service.markReady(id);
    }

    @PostMapping("/{id}/picking-lines/{lineId}/confirm")
    public ExitRequestResponse confirmPicking(@PathVariable UUID id, @PathVariable UUID lineId) {
        return service.confirmPicking(id, lineId);
    }

    @PostMapping("/{id}/picking-lines/{lineId}/anomaly")
    public ExitRequestResponse reportAnomaly(@PathVariable UUID id, @PathVariable UUID lineId,
                                             @RequestBody ReportAnomalyRequest request) {
        return service.reportAnomaly(id, lineId, request);
    }

    @PostMapping("/{id}/ship")
    public ExitRequestResponse ship(@PathVariable UUID id) {
        return service.ship(id);
    }

    @PostMapping("/{id}/cancel")
    public ExitRequestResponse cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }

    @PutMapping("/{id}/appointment")
    public ExitRequestResponse linkAppointment(@PathVariable UUID id, @RequestBody LinkAppointmentRequest request) {
        return service.linkAppointment(id, request);
    }
}
