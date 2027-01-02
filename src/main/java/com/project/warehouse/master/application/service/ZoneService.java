package com.project.warehouse.master.application.service;

import com.project.warehouse.master.api.dto.ZoneRequest;
import com.project.warehouse.master.api.dto.ZoneResponse;
import com.project.warehouse.master.application.exception.ConflictException;
import com.project.warehouse.master.application.exception.ResourceNotFoundException;
import com.project.warehouse.master.domain.model.Zone;
import com.project.warehouse.master.domain.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ZoneService {

    private final ZoneRepository zoneRepository;

    public Page<ZoneResponse> findAll(Pageable pageable) {
        return zoneRepository.findAll(pageable).map(ZoneResponse::from);
    }

    public ZoneResponse findById(Long id) {
        Zone zone = zoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : id=" + id));
        return ZoneResponse.from(zone);
    }

    @Transactional
    public ZoneResponse create(ZoneRequest request) {
        String code = request.code().trim();
        if (zoneRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code de zone déjà utilisé : " + code);
        }
        Zone zone = new Zone();
        applyRequest(zone, code, request);
        return ZoneResponse.from(zoneRepository.save(zone));
    }

    @Transactional
    public ZoneResponse update(Long id, ZoneRequest request) {
        Zone zone = zoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : id=" + id));
        String code = request.code().trim();
        if (!zone.getCode().equalsIgnoreCase(code) && zoneRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Code de zone déjà utilisé : " + code);
        }
        applyRequest(zone, code, request);
        return ZoneResponse.from(zoneRepository.save(zone));
    }

    @Transactional
    public void delete(Long id) {
        if (!zoneRepository.existsById(id)) {
            throw new ResourceNotFoundException("Zone introuvable : id=" + id);
        }
        zoneRepository.deleteById(id);
    }

    private void applyRequest(Zone zone, String code, ZoneRequest request) {
        zone.setCode(code);
        zone.setNom(request.name() != null ? request.name().trim() : null);
        zone.setCapacityPalettes(request.capacityPalettes());
    }
}