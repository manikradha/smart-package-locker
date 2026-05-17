package com.everest.locker.repository;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.exception.InvalidPickupException;
import com.everest.locker.exception.LockerNotFoundException;
import com.everest.locker.exception.NoSuitableLockerException;
import com.everest.locker.service.LockerAllocationStrategy;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * In-memory {@link LockerRepository} backed by a {@link LinkedHashMap} and a
 * single {@link ReentrantLock}.
 *
 * <p>The choice of a coarse repository-wide lock is deliberate: it keeps the
 * code easy to reason about and is more than sufficient for a single station
 * with O(100) lockers. Splitting into per-locker locks would not actually
 * help because the search for a suitable locker has to consider many lockers
 * at once.
 */
public final class InMemoryLockerRepository implements LockerRepository {

    private final Map<String, Locker> lockers = new LinkedHashMap<>();
    private final ReentrantLock lock = new ReentrantLock();

    @Override
    public void save(Locker locker) {
        Objects.requireNonNull(locker, "locker");
        lock.lock();
        try {
            if (lockers.containsKey(locker.id())) {
                throw new IllegalArgumentException("Locker id already exists: " + locker.id());
            }
            lockers.put(locker.id(), locker);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public List<Locker> findAll() {
        lock.lock();
        try {
            return List.copyOf(lockers.values());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Locker findById(String lockerId) {
        Objects.requireNonNull(lockerId, "lockerId");
        lock.lock();
        try {
            Locker locker = lockers.get(lockerId);
            if (locker == null) {
                throw new LockerNotFoundException(lockerId);
            }
            return locker;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Locker allocateAndStore(LockerAllocationStrategy strategy,
                                   Package pkg,
                                   PickupCode code,
                                   Instant when) {
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(pkg, "pkg");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(when, "when");

        lock.lock();
        try {
            if (pickupCodeInUse(code)) {
                // Surface via NoSuitableLockerException-equivalent? No: this is a
                // generator-side problem, not capacity. Throw a dedicated runtime
                // so the service layer can retry with a fresh code.
                throw new DuplicatePickupCodeException(code);
            }
            Optional<Locker> chosen = strategy.select(lockers.values(), pkg);
            if (chosen.isEmpty()) {
                throw new NoSuitableLockerException(pkg.size());
            }
            Locker locker = chosen.get();
            locker.store(pkg, code, when);
            return locker;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public ReleaseResult releasePackage(String lockerId, PickupCode code, Instant when) {
        Objects.requireNonNull(lockerId, "lockerId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(when, "when");

        lock.lock();
        try {
            Locker locker = lockers.get(lockerId);
            if (locker == null) {
                throw new LockerNotFoundException(lockerId);
            }
            Optional<PickupCode> storedCode = locker.pickupCode();
            if (storedCode.isEmpty() || !storedCode.get().equals(code)) {
                throw new InvalidPickupException();
            }
            Instant storedAt = locker.storedAt().orElseThrow(
                    () -> new IllegalStateException("Locker is occupied but has no storedAt"));
            Package released = locker.release();
            if (when.isBefore(storedAt)) {
                // Should never happen with a monotonic clock; guard anyway.
                throw new IllegalStateException("Release time is before store time");
            }
            return new ReleaseResult(released, lockerId, storedAt, when);
        } finally {
            lock.unlock();
        }
    }

    private boolean pickupCodeInUse(PickupCode code) {
        for (Locker l : lockers.values()) {
            if (l.pickupCode().map(code::equals).orElse(false)) {
                return true;
            }
        }
        return false;
    }
}
