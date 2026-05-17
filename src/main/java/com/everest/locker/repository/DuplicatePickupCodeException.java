package com.everest.locker.repository;

import com.everest.locker.domain.PickupCode;
import com.everest.locker.exception.LockerException;

/**
 * Signals that a generated pickup code is already in use by another currently
 * stored package. The service layer is expected to react to this by
 * regenerating the code and retrying the allocation a bounded number of
 * times.
 *
 * <p>Visible to the service layer in {@code com.everest.locker.service} so it
 * can catch and retry; it should not reach end-user code paths because the
 * service guarantees retry-on-collision.
 */
public class DuplicatePickupCodeException extends LockerException {
    public DuplicatePickupCodeException(PickupCode code) {
        super("Pickup code already in use: " + code);
    }
}
