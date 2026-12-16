package com.project.warehouse.billing.service;

import com.project.warehouse.billing.service.BillingLine.BillingLineType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillingCalculatorTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private final BillingCalculator calculator = new BillingCalculator();

    private static TariffSnapshot tariff(String storage, String handling) {
        return new TariffSnapshot(new BigDecimal(storage), new BigDecimal(handling));
    }

    private static BigDecimal tnd(String amount) {
        return new BigDecimal(amount);
    }

    // same number of pallets for every day from "from" to "to"
    private static void fill(Map<LocalDate, Integer> days, LocalDate from, LocalDate to, int pallets) {
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            days.put(d, pallets);
        }
    }

    private static BigDecimal amountOf(BillingResult result, BillingLineType type) {
        return result.lines().stream().filter(l -> l.type() == type).findFirst().orElseThrow().amount();
    }

    @Test
    void palletsEnteringAndLeavingMidMonth() {
        // 10 pallets in on the 10th, 4 out on the 20th
        Map<LocalDate, Integer> days = new HashMap<>();
        fill(days, DEC_2026.atDay(10), DEC_2026.atDay(19), 10);
        fill(days, DEC_2026.atDay(20), DEC_2026.atEndOfMonth(), 6);

        var result = calculator.calculate(
                new BillingInput(DEC_2026, days, 10, 4, tariff("0.500", "2.000")));

        assertThat(result.palletDays()).isEqualTo(172);
        assertThat(result.storageTotal()).isEqualTo(tnd("86.000"));
        assertThat(result.handlingTotal()).isEqualTo(tnd("28.000"));
        assertThat(result.grandTotal()).isEqualTo(tnd("114.000"));
        assertThat(amountOf(result, BillingLineType.HANDLING_IN)).isEqualTo(tnd("20.000"));
        assertThat(amountOf(result, BillingLineType.HANDLING_OUT)).isEqualTo(tnd("8.000"));
    }

    @Test
    void clientWithNoStockAndNoMovementsPaysZero() {
        var result = calculator.calculate(
                new BillingInput(DEC_2026, Map.of(), 0, 0, tariff("0.500", "2.000")));

        assertThat(result.palletDays()).isZero();
        assertThat(result.storageTotal()).isEqualTo(tnd("0.000"));
        assertThat(result.handlingTotal()).isEqualTo(tnd("0.000"));
        assertThat(result.grandTotal()).isEqualTo(tnd("0.000"));
        assertThat(result.lines()).hasSize(3).allMatch(l -> l.amount().equals(tnd("0.000")));
    }

    @Test
    void roundsToThreeDecimalsHalfUp() {
        // 7 * 0.12345 = 0.86415 -> 0.864
        Map<LocalDate, Integer> days = Map.of(DEC_2026.atDay(1), 7);

        var result = calculator.calculate(
                new BillingInput(DEC_2026, days, 1, 0, tariff("0.12345", "0.0005")));

        assertThat(result.storageTotal()).isEqualTo(tnd("0.864"));
        assertThat(result.handlingTotal()).isEqualTo(tnd("0.001"));
        assertThat(result.grandTotal()).isEqualTo(tnd("0.865"));
        assertThat(result.grandTotal().scale()).isEqualTo(3);
    }

    @Test
    void halfMillimeIsRoundedUp() {
        // 0.3345 -> 0.335
        var result = calculator.calculate(new BillingInput(
                DEC_2026, Map.of(DEC_2026.atDay(5), 1), 0, 0, tariff("0.3345", "0")));

        assertThat(result.storageTotal()).isEqualTo(tnd("0.335"));
    }

    @Test
    void totalsAreTheSumOfTheRoundedLines() {
        var result = calculator.calculate(new BillingInput(
                DEC_2026, Map.of(DEC_2026.atDay(1), 3), 3, 3, tariff("0.1111", "0.3335")));

        BigDecimal sumOfLines = result.lines().stream()
                .map(BillingLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(result.grandTotal()).isEqualTo(sumOfLines);
        assertThat(result.grandTotal()).isEqualTo(result.storageTotal().add(result.handlingTotal()));
    }

    @Test
    void leapYearFebruaryCountsTwentyNineDays() {
        YearMonth feb2028 = YearMonth.of(2028, 2);
        Map<LocalDate, Integer> days = new HashMap<>();
        fill(days, feb2028.atDay(1), feb2028.atEndOfMonth(), 5);

        var result = calculator.calculate(
                new BillingInput(feb2028, days, 0, 0, tariff("1.000", "0")));

        assertThat(result.palletDays()).isEqualTo(29 * 5);
        assertThat(result.storageTotal()).isEqualTo(tnd("145.000"));
    }

    @Test
    void linesCarryQuantityAndUnitPrice() {
        var result = calculator.calculate(new BillingInput(
                DEC_2026, Map.of(DEC_2026.atDay(1), 4), 2, 1, tariff("0.250", "1.500")));

        assertThat(result.lines())
                .extracting(BillingLine::type, BillingLine::quantity, BillingLine::unitPrice)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(BillingLineType.STORAGE, 4, tnd("0.250")),
                        org.assertj.core.groups.Tuple.tuple(BillingLineType.HANDLING_IN, 2, tnd("1.500")),
                        org.assertj.core.groups.Tuple.tuple(BillingLineType.HANDLING_OUT, 1, tnd("1.500")));
    }

    @Test
    void rejectsNegativePalletCount() {
        Map<LocalDate, Integer> days = Map.of(DEC_2026.atDay(3), -1);

        assertThatThrownBy(() -> new BillingInput(DEC_2026, days, 0, 0, tariff("0.5", "2")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativeMovements() {
        assertThatThrownBy(() -> new BillingInput(DEC_2026, Map.of(), -2, 0, tariff("0.5", "2")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BillingInput(DEC_2026, Map.of(), 0, -2, tariff("0.5", "2")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsDayOutsideTheBilledMonth() {
        Map<LocalDate, Integer> days = Map.of(LocalDate.of(2026, 11, 30), 5);

        assertThatThrownBy(() -> new BillingInput(DEC_2026, days, 0, 0, tariff("0.5", "2")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outside");
    }

    @Test
    void rejectsNegativeRates() {
        assertThatThrownBy(() -> tariff("-0.5", "2"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
