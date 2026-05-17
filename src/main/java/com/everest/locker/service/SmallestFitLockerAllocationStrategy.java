package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/**
 * Selects the smallest available locker that can accommodate the package.
 *
 * <p>Ties on size are broken deterministically by locker id (ascending), so
 * that allocation is reproducible and easy to reason about in tests.
 */
public final class SmallestFitLockerAllocationStrategy implements LockerAllocationStrategy {

    private static final Comparator<Locker> BY_SIZE_THEN_ID =
            Comparator.comparing(Locker::size).thenComparing(Locker::id);

    @Override
    public Optional<Locker> select(Collection<Locker> candidates, Package pkg) {
        return candidates.stream()
                .filter(locker -> locker.canStore(pkg))
                .min(BY_SIZE_THEN_ID);
    }
}
