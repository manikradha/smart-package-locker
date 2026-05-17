package com.everest.locker.repository;

import com.everest.locker.domain.Package;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Internal value object returned from {@link LockerRepository#releasePackage}
 * carrying the data the service needs to build a customer-facing receipt.
 */
public final class ReleaseResult {

    private final Package releasedPackage;
    private final String lockerId;
    private final Instant storedAt;
    private final Instant releasedAt;

    public ReleaseResult(Package releasedPackage,
                         String lockerId,
                         Instant storedAt,
                         Instant releasedAt) {
        this.releasedPackage = Objects.requireNonNull(releasedPackage, "releasedPackage");
        this.lockerId = Objects.requireNonNull(lockerId, "lockerId");
        this.storedAt = Objects.requireNonNull(storedAt, "storedAt");
        this.releasedAt = Objects.requireNonNull(releasedAt, "releasedAt");
        if (releasedAt.isBefore(storedAt)) {
            throw new IllegalArgumentException("releasedAt must not be before storedAt");
        }
    }

    public Package releasedPackage() {
        return releasedPackage;
    }

    public String lockerId() {
        return lockerId;
    }

    public Instant storedAt() {
        return storedAt;
    }

    public Instant releasedAt() {
        return releasedAt;
    }

    public Duration storedFor() {
        return Duration.between(storedAt, releasedAt);
    }
}
