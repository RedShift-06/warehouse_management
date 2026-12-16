package com.project.warehouse.outbound.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;

import static com.project.warehouse.outbound.entity.ExitRequestStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ExitRequestStatusTest {

    // allowed transitions
    private static final Set<String> ALLOWED = Set.of(
            "CREATED->VALIDATED", "CREATED->CANCELLED",
            "VALIDATED->PREPARING", "VALIDATED->CANCELLED",
            "PREPARING->READY", "PREPARING->CANCELLED",
            "READY->SHIPPED", "READY->CANCELLED");

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "CREATED,   VALIDATED",
            "VALIDATED, PREPARING",
            "PREPARING, READY",
            "READY,     SHIPPED",
            "CREATED,   CANCELLED",
            "VALIDATED, CANCELLED",
            "PREPARING, CANCELLED",
            "READY,     CANCELLED"
    })
    void allowedTransitions(ExitRequestStatus from, ExitRequestStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is refused")
    @CsvSource({
            "CREATED,   PREPARING",
            "CREATED,   SHIPPED",
            "VALIDATED, READY",
            "READY,     PREPARING",
            "VALIDATED, CREATED",
            "SHIPPED,   CANCELLED",
            "SHIPPED,   READY",
            "CANCELLED, CREATED",
            "CANCELLED, VALIDATED"
    })
    void forbiddenTransitions(ExitRequestStatus from, ExitRequestStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest(name = "{0} -> {0} is refused")
    @EnumSource(ExitRequestStatus.class)
    void cannotTransitionToItself(ExitRequestStatus status) {
        assertThat(status.canTransitionTo(status)).isFalse();
    }

    @ParameterizedTest(name = "{0} -> null is refused")
    @EnumSource(ExitRequestStatus.class)
    void nullTargetIsRefused(ExitRequestStatus status) {
        assertThat(status.canTransitionTo(null)).isFalse();
    }

    static Stream<Arguments> everyPair() {
        return Arrays.stream(values())
                .flatMap(from -> Arrays.stream(values()).map(to -> Arguments.of(from, to)));
    }

    // test all the combinations
    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("everyPair")
    void everyPairMatchesTheSpec(ExitRequestStatus from, ExitRequestStatus to) {
        boolean expected = ALLOWED.contains(from + "->" + to);
        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }

    @Test
    void onlyShippedAndCancelledAreFinal() {
        assertThat(Arrays.stream(values()).filter(ExitRequestStatus::isFinal))
                .containsExactlyInAnyOrder(SHIPPED, CANCELLED);
    }
}
