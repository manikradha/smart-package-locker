package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.RetrievalReceipt;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.repository.DuplicatePickupCodeException;
import com.everest.locker.repository.LockerRepository;
import com.everest.locker.repository.ReleaseResult;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Application service tying the locker domain together: this is the entry
 * point used by the CLI and by any future REST controllers.
 *
 * <p>All collaborators are injected through the constructor so the service is
 * trivially unit-testable with deterministic fakes (fixed clock, predictable
 * code generator, custom strategy).
 */
public final class LockerService {

    /**
     * Hard upper bound on how many times {@link #store(Package)} will retry
     * if the {@link PickupCodeGenerator} happens to produce a code already in
     * use. With a half-decent generator this loop is essentially never
     * entered; the cap is just defensive.
     */
    private static final int MAX_CODE_GENERATION_ATTEMPTS = 16;

    private final LockerRepository repository;
    private final LockerAllocationStrategy allocationStrategy;
    private final PickupCodeGenerator pickupCodeGenerator;
    private final StorageChargeCalculator chargeCalculator;
    private final Clock clock;

    public LockerService(LockerRepository repository,
                         LockerAllocationStrategy allocationStrategy,
                         PickupCodeGenerator pickupCodeGenerator,
                         StorageChargeCalculator chargeCalculator,
                         Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.allocationStrategy = Objects.requireNonNull(allocationStrategy, "allocationStrategy");
        this.pickupCodeGenerator = Objects.requireNonNull(pickupCodeGenerator, "pickupCodeGenerator");
        this.chargeCalculator = Objects.requireNonNull(chargeCalculator, "chargeCalculator");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ---------------------------------------------------------------------
    // Level 1: locker creation + storage
    // ---------------------------------------------------------------------

    /**
     * Register a new locker of the given size. The id is generated as
     * {@code <SIZE>-<n>} for clarity in CLI output and tests. Callers wanting
     * a specific id should use {@link #addLocker(Locker)}.
     */
    public Locker createLocker(Size size) {
        Objects.requireNonNull(size, "size");
        long existingOfSize = repository.findAll().stream()
                .filter(l -> l.size() == size)
                .count();
        Locker locker = new Locker(size.name() + "-" + (existingOfSize + 1), size);
        repository.save(locker);
        return locker;
    }

    public void addLocker(Locker locker) {
        repository.save(locker);
    }

    /** Read-only snapshot of every locker with its availability status. */
    public List<Locker> listLockers() {
        return repository.findAll();
    }

    /**
     * Store {@code pkg} in the smallest suitable available locker.
     *
     * @throws com.everest.locker.exception.NoSuitableLockerException
     *         if no available locker can fit the package
     */
    public StorageReceipt store(Package pkg) {
        Objects.requireNonNull(pkg, "pkg");

        for (int attempt = 0; attempt < MAX_CODE_GENERATION_ATTEMPTS; attempt++) {
            PickupCode code = pickupCodeGenerator.generate();
            java.time.Instant now = clock.instant();
            try {
                Locker locker = repository.allocateAndStore(allocationStrategy, pkg, code, now);
                return new StorageReceipt(locker.id(), code, now);
            } catch (DuplicatePickupCodeException collision) {
                // Try again with a fresh code; surface as illegal state only if
                // the generator is so broken it keeps colliding.
            }
        }
        throw new IllegalStateException(
                "Could not generate a unique pickup code after "
                        + MAX_CODE_GENERATION_ATTEMPTS + " attempts");
    }

    // ---------------------------------------------------------------------
    // Level 2: package retrieval
    // ---------------------------------------------------------------------

    /**
     * Retrieve the package stored in {@code lockerId} using {@code code}.
     *
     * @throws com.everest.locker.exception.LockerNotFoundException
     *         if {@code lockerId} is unknown
     * @throws com.everest.locker.exception.InvalidPickupException
     *         if the locker is empty or the pickup code is wrong
     */
    public RetrievalReceipt retrieve(String lockerId, PickupCode code) {
        Objects.requireNonNull(lockerId, "lockerId");
        Objects.requireNonNull(code, "code");

        java.time.Instant now = clock.instant();
        ReleaseResult result = repository.releasePackage(lockerId, code, now);
        Duration storedFor = result.storedFor();
        return new RetrievalReceipt(
                result.releasedPackage(),
                result.lockerId(),
                storedFor,
                chargeCalculator.charge(storedFor));
    }
}
