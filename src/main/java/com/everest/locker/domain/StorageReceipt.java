package com.everest.locker.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Result returned to the delivery agent after a package has been successfully
 * stored.
 *
 * <p>The pickup code is assumed to be delivered to the customer through an
 * external notification system (SMS/email) which is out of scope for this
 * exercise &mdash; we simply expose it on the receipt so callers (or tests)
 * can simulate that hand-off.
 */
public final class StorageReceipt {

    private final String lockerId;
    private final PickupCode pickupCode;
    private final Instant storedAt;

    public StorageReceipt(String lockerId, PickupCode pickupCode, Instant storedAt) {
        this.lockerId = Objects.requireNonNull(lockerId, "lockerId");
        this.pickupCode = Objects.requireNonNull(pickupCode, "pickupCode");
        this.storedAt = Objects.requireNonNull(storedAt, "storedAt");
    }

    public String lockerId() {
        return lockerId;
    }

    public PickupCode pickupCode() {
        return pickupCode;
    }

    public Instant storedAt() {
        return storedAt;
    }

    @Override
    public String toString() {
        return "StorageReceipt{lockerId=" + lockerId
                + ", pickupCode=" + pickupCode
                + ", storedAt=" + storedAt + "}";
    }
}
