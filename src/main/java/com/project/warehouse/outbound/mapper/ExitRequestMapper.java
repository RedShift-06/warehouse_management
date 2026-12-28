package com.project.warehouse.outbound.mapper;

import com.project.warehouse.outbound.dto.ExitRequestResponse;
import com.project.warehouse.outbound.dto.ExitRequestResponse.LineResponse;
import com.project.warehouse.outbound.dto.ExitRequestResponse.PickingLineResponse;
import com.project.warehouse.outbound.entity.ExitRequest;
import com.project.warehouse.outbound.entity.ExitRequestLine;
import com.project.warehouse.outbound.entity.PickingLine;
import org.springframework.stereotype.Component;

// TODO: replace with MapStruct once it is added to the pom
@Component
public class ExitRequestMapper {

    public ExitRequestResponse toResponse(ExitRequest e) {
        return new ExitRequestResponse(
                e.getId(),
                e.getClientId(),
                e.getRequestedDate(),
                e.getStatus(),
                e.getAppointmentId(),
                e.getTruckId(),
                e.getNotes(),
                e.getLines().stream().map(this::toResponse).toList(),
                e.getPickingLines().stream().map(this::toResponse).toList(),
                e.getCreatedAt(),
                e.getUpdatedAt());
    }

    private LineResponse toResponse(ExitRequestLine l) {
        return new LineResponse(l.getId(), l.getProductId(), l.getRequestedPallets());
    }

    private PickingLineResponse toResponse(PickingLine p) {
        return new PickingLineResponse(p.getId(), p.getProductId(), p.getLotId(), p.getLotNumber(),
                p.getLocationCode(), p.getExpiryDate(), p.getPallets(), p.isPicked(), p.getAnomaly());
    }
}
