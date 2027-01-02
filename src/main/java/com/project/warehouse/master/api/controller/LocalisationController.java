package com.project.warehouse.master.api.controller;

import com.project.warehouse.master.api.dto.LocalisationRequest;
import com.project.warehouse.master.api.dto.LocalisationResponse;
import com.project.warehouse.master.application.service.LocalisationService;
import jakarta.validation.Valid;
import java.net.URI;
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

@RestController
@RequestMapping("/api/v1/localisations")
@RequiredArgsConstructor
public class LocalisationController {

    private final LocalisationService localisationService;

    @GetMapping
    public Page<LocalisationResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return localisationService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public LocalisationResponse getById(@PathVariable Long id) {
        return localisationService.findById(id);
    }

    @PostMapping
    public ResponseEntity<LocalisationResponse> create(@Valid @RequestBody LocalisationRequest request) {
        LocalisationResponse created = localisationService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/localisations/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public LocalisationResponse update(
            @PathVariable Long id,
            @Valid @RequestBody LocalisationRequest request
    ) {
        return localisationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        localisationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}