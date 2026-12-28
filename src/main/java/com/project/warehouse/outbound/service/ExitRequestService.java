package com.project.warehouse.outbound.service;

import com.project.warehouse.outbound.dto.CreateExitRequestRequest;
import com.project.warehouse.outbound.dto.ExitRequestResponse;
import com.project.warehouse.outbound.dto.LinkAppointmentRequest;
import com.project.warehouse.outbound.dto.ReportAnomalyRequest;
import com.project.warehouse.outbound.port.InboundPort;
import com.project.warehouse.outbound.port.InboundPort.AppointmentInfo;
import com.project.warehouse.outbound.port.InboundPort.AppointmentType;
import com.project.warehouse.outbound.entity.ExitRequest;
import com.project.warehouse.outbound.entity.ExitRequestLine;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import com.project.warehouse.outbound.entity.PickingLine;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.exception.NotFoundException;
import com.project.warehouse.outbound.mapper.ExitRequestMapper;
import com.project.warehouse.outbound.port.StockPort;
import com.project.warehouse.outbound.repository.ExitRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.project.warehouse.outbound.entity.ExitRequestStatus.*;

@Service
public class ExitRequestService {

    private final ExitRequestRepository repository;
    private final StockPort stockPort;
    private final InboundPort inboundPort;
    private final FefoPicker fefoPicker;
    private final ExitRequestMapper mapper;
    private final Clock clock;

    @Autowired
    public ExitRequestService(ExitRequestRepository repository, StockPort stockPort, InboundPort inboundPort,
                              FefoPicker fefoPicker, ExitRequestMapper mapper) {
        this(repository, stockPort, inboundPort, fefoPicker, mapper, Clock.systemDefaultZone());
    }

    // used by the tests to fix "today"
    ExitRequestService(ExitRequestRepository repository, StockPort stockPort, InboundPort inboundPort,
                       FefoPicker fefoPicker, ExitRequestMapper mapper, Clock clock) {
        this.repository = repository;
        this.stockPort = stockPort;
        this.inboundPort = inboundPort;
        this.fefoPicker = fefoPicker;
        this.mapper = mapper;
        this.clock = clock;
    }

    // BF-48
    @Transactional
    public ExitRequestResponse create(CreateExitRequestRequest request) {
        if (request.clientId() == null) {
            throw new BusinessRuleException("Le client est obligatoire");
        }
        if (request.requestedDate() == null) {
            throw new BusinessRuleException("La date souhaitée est obligatoire");
        }
        if (request.lines() == null || request.lines().isEmpty()) {
            throw new BusinessRuleException("La demande doit contenir au moins un produit");
        }

        ExitRequest exitRequest = new ExitRequest();
        exitRequest.setClientId(request.clientId());
        exitRequest.setRequestedDate(request.requestedDate());
        exitRequest.setNotes(request.notes());
        for (CreateExitRequestRequest.LineRequest line : request.lines()) {
            if (line.productId() == null || line.requestedPallets() <= 0) {
                throw new BusinessRuleException("Chaque ligne doit avoir un produit et une quantité > 0");
            }
            exitRequest.addLine(new ExitRequestLine(line.productId(), line.requestedPallets()));
        }
        return mapper.toResponse(repository.save(exitRequest));
    }

    @Transactional(readOnly = true)
    public ExitRequestResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public List<ExitRequestResponse> list(UUID clientId, ExitRequestStatus status) {
        List<ExitRequest> result;
        if (clientId != null && status != null) {
            result = repository.findByClientIdAndStatusOrderByRequestedDateDesc(clientId, status);
        } else if (clientId != null) {
            result = repository.findByClientIdOrderByRequestedDateDesc(clientId);
        } else if (status != null) {
            result = repository.findByStatusOrderByRequestedDateDesc(status);
        } else {
            result = repository.findAllByOrderByRequestedDateDesc();
        }
        return result.stream().map(mapper::toResponse).toList();
    }

    // BF-49 + BF-50: check stock, then build the picking list with FEFO
    @Transactional
    public ExitRequestResponse validate(UUID id) {
        ExitRequest exitRequest = find(id);
        checkTransition(exitRequest, VALIDATED);
        LocalDate today = LocalDate.now(clock);

        // same product on several lines -> one pick
        Map<UUID, Integer> palletsPerProduct = new LinkedHashMap<>();
        for (ExitRequestLine line : exitRequest.getLines()) {
            palletsPerProduct.merge(line.getProductId(), line.getRequestedPallets(), Integer::sum);
        }

        List<PickingLine> pickingLines = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : palletsPerProduct.entrySet()) {
            UUID productId = entry.getKey();
            List<LotSnapshot> lots = stockPort.findAvailableLots(exitRequest.getClientId(), productId, today);
            PickResult result = fefoPicker.pick(lots, entry.getValue(), today);

            switch (result) {
                case PickResult.Insufficient insufficient -> missing.add("produit " + productId + " : "
                        + insufficient.available() + " palettes disponibles sur " + insufficient.requested());
                case PickResult.Success success -> {
                    for (PickSuggestion s : success.lines()) {
                        pickingLines.add(toPickingLine(productId, s));
                    }
                }
            }
        }

        // nothing is saved if one product is missing
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("Stock insuffisant (" + String.join(", ", missing) + ")");
        }

        pickingLines.forEach(exitRequest::addPickingLine);
        exitRequest.setStatus(VALIDATED);
        return mapper.toResponse(exitRequest);
    }

    @Transactional
    public ExitRequestResponse startPreparation(UUID id) {
        return changeStatus(id, PREPARING);
    }

    // ready only when every pallet was picked
    @Transactional
    public ExitRequestResponse markReady(UUID id) {
        ExitRequest exitRequest = find(id);
        checkTransition(exitRequest, READY);
        long notPicked = exitRequest.getPickingLines().stream().filter(l -> !l.isPicked()).count();
        if (notPicked > 0) {
            throw new BusinessRuleException(notPicked + " ligne(s) de préparation non confirmée(s)");
        }
        exitRequest.setStatus(READY);
        return mapper.toResponse(exitRequest);
    }

    // BF-52: storekeeper confirms a picking line
    @Transactional
    public ExitRequestResponse confirmPicking(UUID id, UUID pickingLineId) {
        ExitRequest exitRequest = find(id);
        PickingLine line = findPickingLine(exitRequest, pickingLineId);
        line.setPicked(true);
        line.setAnomaly(null);
        return mapper.toResponse(exitRequest);
    }

    // BF-52: pallet not found or damaged
    @Transactional
    public ExitRequestResponse reportAnomaly(UUID id, UUID pickingLineId, ReportAnomalyRequest request) {
        if (request.reason() == null || request.reason().isBlank()) {
            throw new BusinessRuleException("Le motif de l'anomalie est obligatoire");
        }
        ExitRequest exitRequest = find(id);
        PickingLine line = findPickingLine(exitRequest, pickingLineId);
        line.setPicked(false);
        line.setAnomaly(request.reason().trim());
        return mapper.toResponse(exitRequest);
    }

    // BF-53: one transaction, if one lot fails everything is rolled back
    @Transactional
    public ExitRequestResponse ship(UUID id) {
        ExitRequest exitRequest = find(id);
        checkTransition(exitRequest, SHIPPED);

        String reference = "EXIT-" + exitRequest.getId();
        for (PickingLine line : exitRequest.getPickingLines()) {
            stockPort.consume(line.getLotId(), line.getPallets(), reference);
        }
        exitRequest.setStatus(SHIPPED);
        return mapper.toResponse(exitRequest);
    }

    @Transactional
    public ExitRequestResponse cancel(UUID id) {
        return changeStatus(id, CANCELLED);
    }

    // BF-51
    @Transactional
    public ExitRequestResponse linkAppointment(UUID id, LinkAppointmentRequest request) {
        ExitRequest exitRequest = find(id);
        if (exitRequest.getStatus().isFinal()) {
            throw new BusinessRuleException("Impossible de modifier une demande " + exitRequest.getStatus());
        }
        if (request.appointmentId() == null) {
            throw new BusinessRuleException("Le rendez-vous est obligatoire");
        }
        AppointmentInfo appointment = inboundPort.findAppointment(request.appointmentId())
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + request.appointmentId()));
        if (appointment.type() != AppointmentType.OUT) {
            throw new BusinessRuleException("Le rendez-vous doit être un rendez-vous de sortie");
        }
        if (!appointment.clientId().equals(exitRequest.getClientId())) {
            throw new BusinessRuleException("Le rendez-vous appartient à un autre client");
        }
        exitRequest.setAppointmentId(request.appointmentId());
        exitRequest.setTruckId(request.truckId());
        return mapper.toResponse(exitRequest);
    }

    private ExitRequestResponse changeStatus(UUID id, ExitRequestStatus target) {
        ExitRequest exitRequest = find(id);
        checkTransition(exitRequest, target);
        exitRequest.setStatus(target);
        return mapper.toResponse(exitRequest);
    }

    private void checkTransition(ExitRequest exitRequest, ExitRequestStatus target) {
        if (!exitRequest.getStatus().canTransitionTo(target)) {
            throw new BusinessRuleException(
                    "Transition impossible : " + exitRequest.getStatus() + " -> " + target);
        }
    }

    private PickingLine findPickingLine(ExitRequest exitRequest, UUID pickingLineId) {
        if (exitRequest.getStatus() != PREPARING) {
            throw new BusinessRuleException("La préparation n'est pas en cours (statut " + exitRequest.getStatus() + ")");
        }
        return exitRequest.getPickingLines().stream()
                .filter(l -> l.getId().equals(pickingLineId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Ligne de préparation introuvable : " + pickingLineId));
    }

    private ExitRequest find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Demande de sortie introuvable : " + id));
    }

    private PickingLine toPickingLine(UUID productId, PickSuggestion s) {
        PickingLine line = new PickingLine();
        line.setProductId(productId);
        line.setLotId(s.lotId());
        line.setLotNumber(s.lotNumber());
        line.setLocationCode(s.locationCode());
        line.setExpiryDate(s.expiryDate());
        line.setPallets(s.pallets());
        return line;
    }
}
