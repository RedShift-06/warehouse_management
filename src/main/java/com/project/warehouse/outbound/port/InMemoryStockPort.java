package com.project.warehouse.outbound.port;

import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.service.LotSnapshot;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// TODO: fake stock until task 4 is merged, then replace with an adapter on their StockService
@Component
public class InMemoryStockPort implements StockPort {

    private record Key(UUID clientId, UUID productId) {
    }

    private final Map<Key, List<LotSnapshot>> lots = new ConcurrentHashMap<>();

    public void addLot(UUID clientId, UUID productId, LotSnapshot lot) {
        lots.computeIfAbsent(new Key(clientId, productId), k -> new ArrayList<>()).add(lot);
    }

    @Override
    public List<LotSnapshot> findAvailableLots(UUID clientId, UUID productId, LocalDate today) {
        return List.copyOf(lots.getOrDefault(new Key(clientId, productId), List.of()));
    }

    @Override
    public synchronized void consume(UUID lotId, int pallets, String reference) {
        for (List<LotSnapshot> list : lots.values()) {
            for (int i = 0; i < list.size(); i++) {
                LotSnapshot lot = list.get(i);
                if (lot.lotId().equals(lotId)) {
                    if (lot.availablePallets() < pallets) {
                        throw new BusinessRuleException("Stock insuffisant sur le lot " + lot.lotNumber());
                    }
                    list.set(i, new LotSnapshot(lot.lotId(), lot.lotNumber(), lot.expiryDate(),
                            lot.availablePallets() - pallets, lot.locationCode()));
                    return;
                }
            }
        }
        throw new BusinessRuleException("Lot introuvable : " + lotId);
    }
}
