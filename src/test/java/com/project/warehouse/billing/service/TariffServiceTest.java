package com.project.warehouse.billing.service;

import com.project.warehouse.billing.dto.CreateTariffRequest;
import com.project.warehouse.billing.dto.TariffResponse;
import com.project.warehouse.billing.mapper.BillingMapper;
import com.project.warehouse.billing.repository.TariffRepository;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TariffServiceTest {

    private static final UUID CLIENT = UUID.randomUUID();
    private static final LocalDate JAN_1 = LocalDate.of(2027, 1, 1);

    @Mock
    private TariffRepository repository;

    private TariffService service;

    @BeforeEach
    void setUp() {
        service = new TariffService(repository, new BillingMapper());
    }

    private static CreateTariffRequest request(String storage, String handling) {
        return new CreateTariffRequest(CLIENT, new BigDecimal(storage), new BigDecimal(handling), JAN_1);
    }

    @Test
    void createSavesRatesWithThreeDecimals() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TariffResponse response = service.create(request("0.5", "2"));

        assertThat(response.storageRate()).isEqualTo(new BigDecimal("0.500"));
        assertThat(response.handlingRate()).isEqualTo(new BigDecimal("2.000"));
    }

    @Test
    void negativeRateIsRefused() {
        assertThatThrownBy(() -> service.create(request("-0.5", "2"))).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void moreThanThreeDecimalsIsRefused() {
        assertThatThrownBy(() -> service.create(request("0.1234", "2")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 décimales");
    }

    @Test
    void twoTariffsOnTheSameDayAreRefused() {
        when(repository.existsByClientIdAndValidFrom(CLIENT, JAN_1)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("0.5", "2"))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void missingClientIsRefused() {
        assertThatThrownBy(() -> service.create(new CreateTariffRequest(null, BigDecimal.ONE, BigDecimal.ONE, JAN_1)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void noCurrentTariffThrowsNotFound() {
        when(repository.findFirstByClientIdAndValidFromLessThanEqualOrderByValidFromDesc(CLIENT, JAN_1))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.current(CLIENT, JAN_1)).isInstanceOf(NotFoundException.class);
    }
}
