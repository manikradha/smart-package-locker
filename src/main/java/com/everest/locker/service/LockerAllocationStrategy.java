package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;

import java.util.Collection;
import java.util.Optional;

/**
 * Strategy for picking a locker for a given package out of a set of
 * candidates.
 *
 * <p>Modelled as a strategy (Open/Closed principle): the current rule is
 * "smallest available locker that fits the package" but the system may later
 * grow alternative policies (load balancing across stations, preferring
 * lockers near the entrance, etc.) without touching the rest of the code.
 */
@FunctionalInterface
public interface LockerAllocationStrategy {

    /**
     * Pick a locker for {@code pkg} from {@code candidates}.
     *
     * <p>The {@code candidates} collection is provided by the repository and is
     * expected to contain only lockers that are currently available. The
     * strategy must still defensively check {@link Locker#canStore(Package)}
     * because availability could in principle change between calls in another
     * implementation.
     *
     * @return the selected locker, or {@link Optional#empty()} if none of the
     *         candidates can accommodate the package
     */
    Optional<Locker> select(Collection<Locker> candidates, Package pkg);
}
