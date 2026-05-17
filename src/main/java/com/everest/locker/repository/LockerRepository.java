package com.everest.locker.repository;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.exception.InvalidPickupException;
import com.everest.locker.exception.LockerNotFoundException;
import com.everest.locker.exception.NoSuitableLockerException;
import com.everest.locker.service.LockerAllocationStrategy;

import java.time.Instant;
import java.util.List;

/**
 * Persistence boundary for lockers.
 *
 * <p>Mutating operations are required to be atomic with respect to each other
 * so that concurrent delivery agents (Level&nbsp;4) cannot end up sharing a
 * locker. The {@code allocateAndStore} / {@code releasePackage} methods are
 * therefore expressed at a coarse enough granularity that an implementation
 * can wrap the entire critical section in a single lock or transaction.
 */
public interface LockerRepository {

    /** Register a new locker with the repository. Ids must be unique. */
    void save(Locker locker);

    /** @return an immutable snapshot of all lockers known to the repository. */
    List<Locker> findAll();

    /**
     * @throws LockerNotFoundException if no locker with that id exists
     */
    Locker findById(String lockerId);

    /**
     * Atomically pick an available locker using {@code strategy} and mark it
     * as holding {@code pkg} under {@code code} as of {@code when}.
     *
     * @return the locker that was allocated and stored into
     * @throws NoSuitableLockerException if the strategy returns no candidate
     */
    Locker allocateAndStore(LockerAllocationStrategy strategy,
                            Package pkg,
                            PickupCode code,
                            Instant when);

    /**
     * Atomically validate the pickup attempt and release the package from the
     * specified locker.
     *
     * @return the result describing the released package and storage timing
     * @throws LockerNotFoundException if {@code lockerId} is unknown
     * @throws InvalidPickupException  if the locker is empty or the code does
     *                                 not match the one issued at storage time
     */
    ReleaseResult releasePackage(String lockerId, PickupCode code, Instant when);
}
