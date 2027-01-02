package com.project.warehouse.master.api.controller;

import com.project.warehouse.master.api.dto.ZoneRequest;
import com.project.warehouse.master.api.dto.ZoneResponse;
import com.project.warehouse.master.application.service.ZoneService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/zones")
@RequiredArgsConstructor
public class ZoneController {
    private final ZoneService zoneService;
    @GetMapping
    public Page<ZoneResponse> list(@PageableDefault(size = 20, sort ="id") Pageable pageable) {
        return zoneService.findAll(pageable);
    }
    @GetMapping("/{id}")
    public ZoneResponse getById(@PathVariable Long id) {
        return zoneService.findById(id);
    }
    @PostMapping
    public ResponseEntity<ZoneResponse> create(@Valid @RequestBody ZoneRequest request) {
        ZoneResponse created = zoneService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/zones/" + created.id())).body(created);
    }


    @PutMapping("/{id}")
    public ZoneResponse update(@PathVariable Long id, @Valid @RequestBody ZoneRequest request) {
        return zoneService.update(id, request);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        zoneService.delete(id);
        return ResponseEntity.noContent().build();
    }
}





