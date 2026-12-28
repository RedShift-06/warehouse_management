package com.project.warehouse.billing.service;

import com.project.warehouse.billing.dto.CreateTariffRequest;
import com.project.warehouse.billing.dto.TariffResponse;
import com.project.warehouse.billing.entity.Tariff;
import com.project.warehouse.billing.mapper.BillingMapper;
import com.project.warehouse.billing.repository.TariffRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException; // TODO: use common exceptions (task 1)
import com.project.warehouse.outbound.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class TariffService {

    private final TariffRepository repository;
    private final BillingMapper mapper;

    public TariffService(TariffRepository repository, BillingMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    // a price change = a new tariff with a new validFrom, old ones are kept for history
    @Transactional
    public TariffResponse create(CreateTariffRequest request) {
        if (request.clientId() == null || request.validFrom() == null) {
            throw new BusinessRuleException("Le client et la date de début sont obligatoires");
        }
        BigDecimal storage = checkRate(request.storageRate(), "Le tarif de stockage");
        BigDecimal handling = checkRate(request.handlingRate(), "Le tarif de manutention");
        if (repository.existsByClientIdAndValidFrom(request.clientId(), request.validFrom())) {
            throw new BusinessRuleException("Un tarif existe déjà pour ce client à partir du " + request.validFrom());
        }

        Tariff tariff = new Tariff();
        tariff.setClientId(request.clientId());
        tariff.setStorageRate(storage);
        tariff.setHandlingRate(handling);
        tariff.setValidFrom(request.validFrom());
        return mapper.toResponse(repository.save(tariff));
    }

    @Transactional(readOnly = true)
    public List<TariffResponse> listByClient(UUID clientId) {
        return repository.findByClientIdOrderByValidFromDesc(clientId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TariffResponse current(UUID clientId, LocalDate date) {
        return repository.findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(clientId, date)
                .map(mapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Aucun tarif pour ce client au " + date));
    }

    private BigDecimal checkRate(BigDecimal rate, String label) {
        if (rate == null || rate.signum() < 0) {
            throw new BusinessRuleException(label + " doit être positif");
        }
        if (rate.stripTrailingZeros().scale() > 3) {
            throw new BusinessRuleException(label + " a plus de 3 décimales");
        }
        return rate.setScale(3, RoundingMode.UNNECESSARY);
    }
}
