package com.project.warehouse.outbound.port;

import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.service.LotSnapshot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryStockPortTest {

    private final InMemoryStockPort stock = new InMemoryStockPort();
    private final UUID client = UUID.randomUUID();
    private final UUID product = UUID.randomUUID();
    private final LocalDate today = LocalDate.of(2026, 12, 26);

    @Test
    void consumeDecreasesAvailablePallets() {
        LotSnapshot lot = new LotSnapshot(UUID.randomUUID(), "L1", today.plusDays(30), 10, "A-01");
        stock.addLot(client, product, lot);

        stock.consume(lot.lotId(), 4, "EXIT-1");

        assertThat(stock.findAvailableLots(client, product, today).getFirst().availablePallets()).isEqualTo(6);
    }

    @Test
    void consumeMoreThanAvailableThrows() {
        LotSnapshot lot = new LotSnapshot(UUID.randomUUID(), "L1", today.plusDays(30), 2, "A-01");
        stock.addLot(client, product, lot);

        assertThatThrownBy(() -> stock.consume(lot.lotId(), 3, "EXIT-1")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void consumeUnknownLotThrows() {
        assertThatThrownBy(() -> stock.consume(UUID.randomUUID(), 1, "EXIT-1"))
                .isInstanceOf(BusinessRuleException.class);
    }
}
