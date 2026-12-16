package com.project.warehouse.outbound.service;

import java.util.List;

public sealed interface PickResult {

    record Success(List<PickSuggestion> lines) implements PickResult {
        public Success {
            lines = List.copyOf(lines);
        }

        public int totalPallets() {
            return lines.stream().mapToInt(PickSuggestion::pallets).sum();
        }
    }

    // not enough stock, nothing is picked
    record Insufficient(int requested, int available) implements PickResult {
    }
}
