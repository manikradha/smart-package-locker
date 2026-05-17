package com.everest.locker.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the tiered pricing rule:
 * <ul>
 *   <li>X per day for the first 5 days,</li>
 *   <li>2X per day for the next 5 days,</li>
 *   <li>3X per day for every additional day,</li>
 * </ul>
 * counting any started 24h window as a full day.
 */
class TieredStorageChargeCalculatorTest {

    private final StorageChargeCalculator calc =
            new TieredStorageChargeCalculator(new BigDecimal("2"));

    @Test
    void zeroDurationCostsNothing() {
        assertThat(calc.charge(Duration.ZERO))
                .isEqualByComparingTo("0");
    }

    @Test
    void anyStartedDayChargesAtLeastOneFullDay() {
        assertThat(calc.charge(Duration.ofMinutes(5)))
                .isEqualByComparingTo("2");
    }

    @Test
    void exactly24hStillCountsAsOneDay() {
        assertThat(calc.charge(Duration.ofHours(24)))
                .isEqualByComparingTo("2");
    }

    @Test
    void rollsOverToSecondDayJustAfter24h() {
        assertThat(calc.charge(Duration.ofHours(24).plusMillis(1)))
                .isEqualByComparingTo("4");
    }

    @Test
    void chargesFlatRateThroughoutFirstTier() {
        // 5 days * X = 5 * 2 = 10
        assertThat(calc.charge(Duration.ofDays(5)))
                .isEqualByComparingTo("10");
    }

    @Test
    void chargesDoubleRateInSecondTier() {
        // 7 days = 5 days * X + 2 days * 2X = 5*2 + 2*4 = 10 + 8 = 18
        assertThat(calc.charge(Duration.ofDays(7)))
                .isEqualByComparingTo("18");
    }

    @Test
    void chargesTripleRateInThirdTier() {
        // 12 days = 5*X + 5*2X + 2*3X = 10 + 20 + 12 = 42
        assertThat(calc.charge(Duration.ofDays(12)))
                .isEqualByComparingTo("42");
    }

    @Test
    void chargesAllThreeTiersForAVeryLongStay() {
        // 30 days = 5*X + 5*2X + 20*3X = 10 + 20 + 120 = 150
        assertThat(calc.charge(Duration.ofDays(30)))
                .isEqualByComparingTo("150");
    }

    @Test
    void rejectsNegativeDuration() {
        assertThatThrownBy(() -> calc.charge(Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void respectsCustomTierSizes() {
        // 2 days in tier 1, then 1 day per tier of size 1 -> tier3
        StorageChargeCalculator custom =
                new TieredStorageChargeCalculator(new BigDecimal("1"), 2, 1);

        // 4 days: 2*1 + 1*2 + 1*3 = 7
        assertThat(custom.charge(Duration.ofDays(4)))
                .isEqualByComparingTo("7");
    }

    @Test
    void rejectsNegativeBaseRate() {
        assertThatThrownBy(() ->
                new TieredStorageChargeCalculator(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
