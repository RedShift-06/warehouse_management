package com.project.warehouse.billing.service;

import com.project.warehouse.billing.dto.InvoiceGenerationResponse;
import com.project.warehouse.billing.dto.InvoiceResponse;
import com.project.warehouse.billing.entity.Invoice;
import com.project.warehouse.billing.entity.InvoiceStatus;
import com.project.warehouse.billing.entity.Tariff;
import com.project.warehouse.billing.mapper.BillingMapper;
import com.project.warehouse.billing.port.BillingDataPort;
import com.project.warehouse.billing.repository.InvoiceRepository;
import com.project.warehouse.billing.repository.TariffRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);
    private static final YearMonth NOV = YearMonth.of(2026, 11);

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private TariffRepository tariffRepository;

    @Mock
    private BillingDataPort dataPort;

    private InvoiceService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new InvoiceService(invoiceRepository, tariffRepository, dataPort,
                new BillingCalculator(), new BillingMapper(), clock);
    }

    private static Tariff tariff(UUID client, String storage, String handling) {
        Tariff t = new Tariff();
        t.setClientId(client);
        t.setStorageRate(new BigDecimal(storage));
        t.setHandlingRate(new BigDecimal(handling));
        t.setValidFrom(LocalDate.of(2026, 1, 1));
        return t;
    }

    private Invoice invoice(InvoiceStatus status) {
        Invoice i = new Invoice();
        i.setId(UUID.randomUUID());
        i.setStatus(status);
        i.setStorageTotal(BigDecimal.ZERO);
        i.setHandlingTotal(BigDecimal.ZERO);
        i.setGrandTotal(BigDecimal.ZERO);
        when(invoiceRepository.findById(i.getId())).thenReturn(Optional.of(i));
        return i;
    }

    @Test
    void generatesOneStatementPerClientWithATariff() {
        UUID client = UUID.randomUUID();
        when(tariffRepository.findClientIdsWithTariffOn(NOV.atEndOfMonth())).thenReturn(List.of(client));
        when(tariffRepository.findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(client, NOV.atEndOfMonth()))
                .thenReturn(Optional.of(tariff(client, "0.500", "2.000")));
        // 10 pallets for the 30 days of November
        Map<LocalDate, Integer> days = new HashMap<>();
        for (int d = 1; d <= 30; d++) {
            days.put(NOV.atDay(d), 10);
        }
        when(dataPort.dailyPallets(client, NOV)).thenReturn(days);
        when(dataPort.palletsIn(client, NOV)).thenReturn(10);
        when(dataPort.palletsOut(client, NOV)).thenReturn(5);
        when(invoiceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InvoiceGenerationResponse response = service.generateForMonth(2026, 11);

        assertThat(response.generated()).hasSize(1);
        InvoiceResponse invoice = response.generated().getFirst();
        assertThat(invoice.palletDays()).isEqualTo(300);
        assertThat(invoice.storageTotal()).isEqualTo(new BigDecimal("150.000"));
        assertThat(invoice.handlingTotal()).isEqualTo(new BigDecimal("30.000"));
        assertThat(invoice.grandTotal()).isEqualTo(new BigDecimal("180.000"));
        assertThat(invoice.status()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(invoice.lines()).hasSize(3);
    }

    @Test
    void clientAlreadyBilledIsSkipped() {
        UUID client = UUID.randomUUID();
        when(tariffRepository.findClientIdsWithTariffOn(NOV.atEndOfMonth())).thenReturn(List.of(client));
        when(invoiceRepository.existsByClientIdAndPeriodYearAndPeriodMonth(client, 2026, 11)).thenReturn(true);

        InvoiceGenerationResponse response = service.generateForMonth(2026, 11);

        assertThat(response.generated()).isEmpty();
        assertThat(response.alreadyBilled()).containsExactly(client);
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void clientWithNoStockGetsAZeroStatement() {
        UUID client = UUID.randomUUID();
        when(tariffRepository.findClientIdsWithTariffOn(NOV.atEndOfMonth())).thenReturn(List.of(client));
        when(tariffRepository.findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(client, NOV.atEndOfMonth()))
                .thenReturn(Optional.of(tariff(client, "0.500", "2.000")));
        when(dataPort.dailyPallets(client, NOV)).thenReturn(Map.of());
        when(invoiceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InvoiceResponse invoice = service.generateForMonth(2026, 11).generated().getFirst();

        assertThat(invoice.grandTotal()).isEqualTo(new BigDecimal("0.000"));
    }

    @Test
    void currentMonthCannotBeBilled() {
        assertThatThrownBy(() -> service.generateForMonth(2026, 12))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("pas encore terminé");
        verifyNoInteractions(tariffRepository);
    }

    @Test
    void invalidMonthIsRefused() {
        assertThatThrownBy(() -> service.generateForMonth(2026, 13)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void badDataFromStockIsReportedClearly() {
        UUID client = UUID.randomUUID();
        when(tariffRepository.findClientIdsWithTariffOn(NOV.atEndOfMonth())).thenReturn(List.of(client));
        when(tariffRepository.findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(client, NOV.atEndOfMonth()))
                .thenReturn(Optional.of(tariff(client, "0.500", "2.000")));
        // a December day in a November statement
        when(dataPort.dailyPallets(client, NOV)).thenReturn(Map.of(LocalDate.of(2026, 12, 1), 3));

        assertThatThrownBy(() -> service.generateForMonth(2026, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Données de stock invalides");
    }

    @Test
    void markPaidSetsStatusAndDate() {
        Invoice i = invoice(InvoiceStatus.UNPAID);

        InvoiceResponse response = service.markPaid(i.getId());

        assertThat(response.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(response.paidAt()).isNotNull();
    }

    @Test
    void cannotPayTwice() {
        Invoice i = invoice(InvoiceStatus.PAID);

        assertThatThrownBy(() -> service.markPaid(i.getId())).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markUnpaidClearsTheDate() {
        Invoice i = invoice(InvoiceStatus.PAID);
        i.setPaidAt(TODAY.atStartOfDay());

        InvoiceResponse response = service.markUnpaid(i.getId());

        assertThat(response.status()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(response.paidAt()).isNull();
    }

    @Test
    void unknownInvoiceThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(invoiceRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(NotFoundException.class);
    }
}
