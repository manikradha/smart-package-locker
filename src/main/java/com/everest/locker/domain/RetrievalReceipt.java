package com.everest.locker.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Result returned to the customer after a successful pickup.
 *
 * <p>Includes the retrieved package, how long it stayed in the locker and the
 * computed storage charge (Level&nbsp;3).
 */
public final class RetrievalReceipt {

    private final Package retrievedPackage;
    private final String lockerId;
    private final Duration storedFor;
    private final BigDecimal storageCharge;

    public RetrievalReceipt(Package retrievedPackage,
                            String lockerId,
                            Duration storedFor,
                            BigDecimal storageCharge) {
        this.retrievedPackage = Objects.requireNonNull(retrievedPackage, "retrievedPackage");
        this.lockerId = Objects.requireNonNull(lockerId, "lockerId");
        this.storedFor = Objects.requireNonNull(storedFor, "storedFor");
        this.storageCharge = Objects.requireNonNull(storageCharge, "storageCharge");
    }

    public Package retrievedPackage() {
        return retrievedPackage;
    }

    public String lockerId() {
        return lockerId;
    }

    public Duration storedFor() {
        return storedFor;
    }

    public BigDecimal storageCharge() {
        return storageCharge;
    }

    @Override
    public String toString() {
        return "RetrievalReceipt{package=" + retrievedPackage
                + ", lockerId=" + lockerId
                + ", storedFor=" + storedFor
                + ", storageCharge=" + storageCharge + "}";
    }
}
