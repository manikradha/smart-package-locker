package com.everest.locker.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Default tiered pricing rule described in the challenge brief:
 *
 * <ul>
 *   <li>{@code X}  units / day for the first {@code firstTierDays} days</li>
 *   <li>{@code 2X} units / day for the next  {@code secondTierDays} days</li>
 *   <li>{@code 3X} units / day for every additional day beyond that</li>
 * </ul>
 *
 * <p>A "day" is a 24-hour window starting from the moment the package was
 * stored. Any started day is billed in full, i.e. the number of charged days
 * is {@code ceil(durationHours / 24)}. Zero duration produces zero charge.
 */
public final class TieredStorageChargeCalculator implements StorageChargeCalculator {

    private static final long MILLIS_PER_DAY = Duration.ofDays(1).toMillis();

    private final BigDecimal baseRatePerDay;
    private final int firstTierDays;
    private final int secondTierDays;

    /**
     * Creates a calculator using the default tier sizes from the challenge
     * brief (5 / 5 / unbounded).
     */
    public TieredStorageChargeCalculator(BigDecimal baseRatePerDay) {
        this(baseRatePerDay, 5, 5);
    }

    public TieredStorageChargeCalculator(BigDecimal baseRatePerDay,
                                         int firstTierDays,
                                         int secondTierDays) {
        this.baseRatePerDay = Objects.requireNonNull(baseRatePerDay, "baseRatePerDay");
        if (baseRatePerDay.signum() < 0) {
            throw new IllegalArgumentException("baseRatePerDay must be non-negative");
        }
        if (firstTierDays < 0 || secondTierDays < 0) {
            throw new IllegalArgumentException("tier sizes must be non-negative");
        }
        this.firstTierDays = firstTierDays;
        this.secondTierDays = secondTierDays;
    }

    @Override
    public BigDecimal charge(Duration storedFor) {
        Objects.requireNonNull(storedFor, "storedFor");
        if (storedFor.isNegative()) {
            throw new IllegalArgumentException("storedFor must not be negative");
        }

        long totalDays = chargedDays(storedFor);
        if (totalDays == 0) {
            return BigDecimal.ZERO;
        }

        long tier1 = Math.min(totalDays, firstTierDays);
        long tier2 = Math.max(0, Math.min(totalDays - firstTierDays, secondTierDays));
        long tier3 = Math.max(0, totalDays - (long) firstTierDays - (long) secondTierDays);

        BigDecimal total = baseRatePerDay.multiply(BigDecimal.valueOf(tier1));
        total = total.add(baseRatePerDay.multiply(BigDecimal.valueOf(2L * tier2)));
        total = total.add(baseRatePerDay.multiply(BigDecimal.valueOf(3L * tier3)));
        return total;
    }

    /**
     * Number of 24-hour windows the package occupied, with any started window
     * counting as a full day. Exposed package-private for tests.
     */
    static long chargedDays(Duration storedFor) {
        long millis = storedFor.toMillis();
        if (millis <= 0) {
            return 0L;
        }
        // ceil(millis / MILLIS_PER_DAY) for positive millis without floating point.
        return (millis + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY;
    }
}
