package com.project.warehouse.billing.controller;

import com.project.warehouse.billing.dto.InvoiceGenerationResponse;
import com.project.warehouse.billing.dto.InvoiceResponse;
import com.project.warehouse.billing.service.InvoiceService;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// TODO: @PreAuthorize (manager, accountant, admin) when security is ready
// TODO: GET /{id}/pdf when OpenPDF is in the pom (BF-58)
@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    // e.g. POST /api/v1/invoices/generate?year=2026&month=11
    @PostMapping("/generate")
    public InvoiceGenerationResponse generate(@RequestParam int year, @RequestParam int month) {
        return service.generateForMonth(year, month);
    }

    // ?clientId=... (history of a client) or ?year=2026&month=11 (all clients of a month)
    @GetMapping
    public List<InvoiceResponse> list(@RequestParam(required = false) UUID clientId,
                                      @RequestParam(required = false) Integer year,
                                      @RequestParam(required = false) Integer month) {
        if (clientId != null) {
            return service.listByClient(clientId);
        }
        if (year != null && month != null) {
            return service.listByPeriod(year, month);
        }
        throw new BusinessRuleException("Indiquez clientId ou year + month");
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/pay")
    public InvoiceResponse markPaid(@PathVariable UUID id) {
        return service.markPaid(id);
    }

    @PostMapping("/{id}/unpay")
    public InvoiceResponse markUnpaid(@PathVariable UUID id) {
        return service.markUnpaid(id);
    }
}
