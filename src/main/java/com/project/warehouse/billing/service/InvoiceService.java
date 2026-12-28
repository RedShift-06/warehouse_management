package com.project.warehouse.billing.service;

import com.project.warehouse.billing.dto.InvoiceGenerationResponse;
import com.project.warehouse.billing.dto.InvoiceResponse;
import com.project.warehouse.billing.entity.Invoice;
import com.project.warehouse.billing.entity.InvoiceLine;
import com.project.warehouse.billing.entity.InvoiceStatus;
import com.project.warehouse.billing.entity.Tariff;
import com.project.warehouse.billing.mapper.BillingMapper;
import com.project.warehouse.billing.port.BillingDataPort;
import com.project.warehouse.billing.repository.InvoiceRepository;
import com.project.warehouse.billing.repository.TariffRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException; // TODO: use common exceptions (task 1)
import com.project.warehouse.outbound.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final TariffRepository tariffRepository;
    private final BillingDataPort billingDataPort;
    private final BillingCalculator calculator;
    private final BillingMapper mapper;
    private final Clock clock;

    @Autowired
    public InvoiceService(InvoiceRepository invoiceRepository, TariffRepository tariffRepository,
                          BillingDataPort billingDataPort, BillingCalculator calculator, BillingMapper mapper) {
        this(invoiceRepository, tariffRepository, billingDataPort, calculator, mapper, Clock.systemDefaultZone());
    }

    InvoiceService(InvoiceRepository invoiceRepository, TariffRepository tariffRepository,
                   BillingDataPort billingDataPort, BillingCalculator calculator, BillingMapper mapper, Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.tariffRepository = tariffRepository;
        this.billingDataPort = billingDataPort;
        this.calculator = calculator;
        this.mapper = mapper;
        this.clock = clock;
    }

    // BF-56 + BF-57: one statement per client that has a tariff, skip the ones already billed
    @Transactional
    public InvoiceGenerationResponse generateForMonth(int year, int month) {
        YearMonth period = toPeriod(year, month);
        if (!period.isBefore(YearMonth.now(clock))) {
            throw new BusinessRuleException("Le mois " + period + " n'est pas encore terminé");
        }

        // we use the tariff in force on the last day of the month
        LocalDate lastDay = period.atEndOfMonth();
        List<UUID> clients = tariffRepository.findClientIdsWithTariffOn(lastDay).stream().sorted().toList();

        List<InvoiceResponse> generated = new ArrayList<>();
        List<UUID> alreadyBilled = new ArrayList<>();
        for (UUID clientId : clients) {
            if (invoiceRepository.existsByClientIdAndPeriodYearAndPeriodMonth(clientId, year, month)) {
                alreadyBilled.add(clientId);
                continue;
            }
            Tariff tariff = tariffRepository
                    .findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(clientId, lastDay)
                    .orElseThrow();
            Invoice invoice = invoiceRepository.save(buildInvoice(clientId, period, tariff));
            generated.add(mapper.toResponse(invoice));
        }
        return new InvoiceGenerationResponse(year, month, generated, alreadyBilled);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    // BF-59
    @Transactional(readOnly = true)
    public List<InvoiceResponse> listByClient(UUID clientId) {
        return invoiceRepository.findByClientIdOrderByPeriodYearDescPeriodMonthDesc(clientId).stream()
                .map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listByPeriod(int year, int month) {
        YearMonth period = toPeriod(year, month);
        return invoiceRepository.findByPeriodYearAndPeriodMonth(period.getYear(), period.getMonthValue()).stream()
                .map(mapper::toResponse).toList();
    }

    // BF-60 (P3)
    @Transactional
    public InvoiceResponse markPaid(UUID id) {
        Invoice invoice = find(id);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessRuleException("Ce relevé est déjà payé");
        }
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now(clock));
        return mapper.toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse markUnpaid(UUID id) {
        Invoice invoice = find(id);
        if (invoice.getStatus() == InvoiceStatus.UNPAID) {
            throw new BusinessRuleException("Ce relevé est déjà impayé");
        }
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setPaidAt(null);
        return mapper.toResponse(invoice);
    }

    private Invoice buildInvoice(UUID clientId, YearMonth period, Tariff tariff) {
        int palletsIn = billingDataPort.palletsIn(clientId, period);
        int palletsOut = billingDataPort.palletsOut(clientId, period);
        BillingResult result;
        try {
            result = calculator.calculate(new BillingInput(
                    period,
                    billingDataPort.dailyPallets(clientId, period),
                    palletsIn,
                    palletsOut,
                    new TariffSnapshot(tariff.getStorageRate(), tariff.getHandlingRate())));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Données de stock invalides pour le client " + clientId + " : " + e.getMessage());
        }

        Invoice invoice = new Invoice();
        invoice.setClientId(clientId);
        invoice.setPeriodYear(period.getYear());
        invoice.setPeriodMonth(period.getMonthValue());
        invoice.setPalletDays(result.palletDays());
        invoice.setPalletsIn(palletsIn);
        invoice.setPalletsOut(palletsOut);
        invoice.setStorageTotal(result.storageTotal());
        invoice.setHandlingTotal(result.handlingTotal());
        invoice.setGrandTotal(result.grandTotal());
        for (BillingLine l : result.lines()) {
            InvoiceLine line = new InvoiceLine();
            line.setType(l.type());
            line.setDescription(l.description());
            line.setQuantity(l.quantity());
            line.setUnitPrice(l.unitPrice());
            line.setAmount(l.amount());
            invoice.addLine(line);
        }
        return invoice;
    }

    private YearMonth toPeriod(int year, int month) {
        try {
            return YearMonth.of(year, month);
        } catch (DateTimeException e) {
            throw new BusinessRuleException("Période invalide : " + year + "-" + month);
        }
    }

    private Invoice find(UUID id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Relevé introuvable : " + id));
    }
}
