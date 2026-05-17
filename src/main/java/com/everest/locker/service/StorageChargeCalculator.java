package com.everest.locker.service;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Calculates the storage charge for a package that stayed in a locker for a
 * given amount of time.
 *
 * <p>Kept as a separate strategy so the pricing policy can evolve (free first
 * day, weekend discounts, ...) without touching the locker service.
 */
@FunctionalInterface
public interface StorageChargeCalculator {

    /**
     * @param storedFor how long the package was in the locker, never {@code null}
     *                  and never negative
     * @return the total amount to charge, never {@code null}, never negative
     */
    BigDecimal charge(Duration storedFor);
}
