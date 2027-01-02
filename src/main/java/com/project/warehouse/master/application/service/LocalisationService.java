package com.project.warehouse.master.application.service;

import com.project.warehouse.master.api.dto.LocalisationRequest;
import com.project.warehouse.master.api.dto.LocalisationResponse;
import com.project.warehouse.master.application.exception.ConflictException;
import com.project.warehouse.master.application.exception.ResourceNotFoundException;
import com.project.warehouse.master.domain.model.Localisation;
import com.project.warehouse.master.domain.model.Zone;
import com.project.warehouse.master.domain.repository.LocalisationRepository;
import com.project.warehouse.master.domain.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)

public class LocalisationService {

    private final LocalisationRepository localisationRepository;
    private final ZoneRepository zoneRepository;

    public Page<LocalisationResponse> findAll(Pageable pageable) {
        return localisationRepository.findAll(pageable).map(LocalisationResponse::from);
    }

    public LocalisationResponse findById(Long id) {
        Localisation localisation = localisationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Localisation introuvable : id=" + id));
        return LocalisationResponse.from(localisation);
    }

    @Transactional
    public LocalisationResponse create(LocalisationRequest request) {
        String code = request.code().trim();
        if (localisationRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code localisation déjà utilisé : " + code);
        }

        Zone zone = zoneRepository.findById(request.zone_id())
                .orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : id=" + request.zone_id()));

        Localisation localisation = new Localisation();
        applyRequest(localisation, code, request, zone);
        return LocalisationResponse.from(localisationRepository.save(localisation));
    }

    @Transactional
    public LocalisationResponse update(Long id, LocalisationRequest request) {
        Localisation localisation = localisationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Localisation introuvable : id=" + id));

        String code = request.code().trim();
        if (!localisation.getCode().equalsIgnoreCase(code) && localisationRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code localisation déjà utilisé : " + code);
        }

        Zone zone = zoneRepository.findById(request.zone_id())
                .orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : id=" + request.zone_id()));

        applyRequest(localisation, code, request, zone);
        return LocalisationResponse.from(localisationRepository.save(localisation));
    }

    private void applyRequest(Localisation localisation, String code, LocalisationRequest request, Zone zone) {
        localisation.setCode(code);
        localisation.setZone(zone);

    }
    @Transactional
    public void delete(Long id) {
        if (!localisationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Localisation introuvable : id=" + id);
        }
        localisationRepository.deleteById(id);
    }
}