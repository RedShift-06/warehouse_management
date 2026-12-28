package com.project.warehouse.billing.controller;

import com.project.warehouse.billing.dto.CreateTariffRequest;
import com.project.warehouse.billing.dto.TariffResponse;
import com.project.warehouse.billing.service.TariffService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// TODO: @PreAuthorize (manager, accountant, admin) when security is ready
@RestController
@RequestMapping("/api/v1/tariffs")
public class TariffController {

    private final TariffService service;

    public TariffController(TariffService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TariffResponse create(@RequestBody CreateTariffRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<TariffResponse> listByClient(@RequestParam UUID clientId) {
        return service.listByClient(clientId);
    }

    @GetMapping("/current")
    public TariffResponse current(@RequestParam UUID clientId,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.current(clientId, date != null ? date : LocalDate.now());
    }
}
