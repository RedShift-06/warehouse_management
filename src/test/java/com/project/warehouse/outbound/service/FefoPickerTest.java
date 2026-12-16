package com.project.warehouse.outbound.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FefoPickerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    private final FefoPicker picker = new FefoPicker();

    private static LotSnapshot lot(String number, LocalDate expiry, int pallets) {
        return new LotSnapshot(UUID.randomUUID(), number, expiry, pallets, "A-" + number);
    }

    private static PickResult.Success success(PickResult result) {
        assertThat(result).isInstanceOf(PickResult.Success.class);
        return (PickResult.Success) result;
    }

    @Test
    void picksEarliestExpiryFirstEvenWhenInputIsUnsorted() {
        var late = lot("L3", TODAY.plusDays(90), 10);
        var early = lot("L1", TODAY.plusDays(10), 10);
        var middle = lot("L2", TODAY.plusDays(30), 10);

        var result = success(picker.pick(List.of(late, early, middle), 5, TODAY));

        assertThat(result.lines()).hasSize(1);
        assertThat(result.lines().getFirst().lotNumber()).isEqualTo("L1");
        assertThat(result.lines().getFirst().pallets()).isEqualTo(5);
    }

    @Test
    void spansSeveralLotsWhenOneIsNotEnough() {
        var first = lot("L1", TODAY.plusDays(5), 4);
        var second = lot("L2", TODAY.plusDays(15), 6);
        var third = lot("L3", TODAY.plusDays(25), 10);

        var result = success(picker.pick(List.of(third, second, first), 12, TODAY));

        assertThat(result.lines())
                .extracting(PickSuggestion::lotNumber, PickSuggestion::pallets)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("L1", 4),
                        org.assertj.core.groups.Tuple.tuple("L2", 6),
                        org.assertj.core.groups.Tuple.tuple("L3", 2));
        assertThat(result.totalPallets()).isEqualTo(12);
    }

    @Test
    void skipsExpiredLotsAndLotsExpiringToday() {
        var expired = lot("OLD", TODAY.minusDays(1), 50);
        var expiresToday = lot("TODAY", TODAY, 50);
        var valid = lot("OK", TODAY.plusDays(1), 10);

        var result = success(picker.pick(List.of(expired, expiresToday, valid), 3, TODAY));

        assertThat(result.lines()).extracting(PickSuggestion::lotNumber).containsExactly("OK");
    }

    @Test
    void returnsInsufficientWithoutPartialPicking() {
        var a = lot("L1", TODAY.plusDays(10), 3);
        var b = lot("L2", TODAY.plusDays(20), 4);
        var expired = lot("OLD", TODAY.minusDays(3), 100);

        var result = picker.pick(List.of(a, b, expired), 10, TODAY);

        assertThat(result).isEqualTo(new PickResult.Insufficient(10, 7));
    }

    @Test
    void exactMatchUsesAllStock() {
        var a = lot("L1", TODAY.plusDays(10), 3);
        var b = lot("L2", TODAY.plusDays(20), 4);

        var result = success(picker.pick(List.of(a, b), 7, TODAY));

        assertThat(result.totalPallets()).isEqualTo(7);
        assertThat(result.lines()).hasSize(2);
    }

    @Test
    void sameExpiryIsOrderedByLotNumber() {
        var expiry = TODAY.plusDays(30);
        var b = lot("LOT-B", expiry, 5);
        var a = lot("LOT-A", expiry, 5);

        var result = success(picker.pick(List.of(b, a), 7, TODAY));

        assertThat(result.lines()).extracting(PickSuggestion::lotNumber)
                .containsExactly("LOT-A", "LOT-B");
    }

    @Test
    void ignoresLotsWithZeroPallets() {
        var empty = lot("EMPTY", TODAY.plusDays(1), 0);
        var full = lot("FULL", TODAY.plusDays(60), 5);

        var result = success(picker.pick(List.of(empty, full), 2, TODAY));

        assertThat(result.lines()).extracting(PickSuggestion::lotNumber).containsExactly("FULL");
    }

    @Test
    void emptyLotListIsInsufficient() {
        assertThat(picker.pick(List.of(), 1, TODAY)).isEqualTo(new PickResult.Insufficient(1, 0));
    }

    @Test
    void rejectsNonPositiveRequest() {
        var lots = List.of(lot("L1", TODAY.plusDays(10), 5));

        assertThatThrownBy(() -> picker.pick(lots, 0, TODAY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> picker.pick(lots, -3, TODAY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keepsLocationAndExpiryOnEachLine() {
        var a = lot("L1", TODAY.plusDays(10), 5);

        var line = success(picker.pick(List.of(a), 2, TODAY)).lines().getFirst();

        assertThat(line.lotId()).isEqualTo(a.lotId());
        assertThat(line.locationCode()).isEqualTo("A-L1");
        assertThat(line.expiryDate()).isEqualTo(a.expiryDate());
    }
}
