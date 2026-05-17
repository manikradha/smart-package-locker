package com.everest.locker.service;

import com.everest.locker.domain.PickupCode;

/**
 * Generates pickup codes for newly stored packages.
 *
 * <p>Behind an interface so that tests can supply deterministic codes and so
 * that production deployments can swap in numeric OTPs, short URL tokens,
 * etc. without changing the service.
 */
@FunctionalInterface
public interface PickupCodeGenerator {
    PickupCode generate();
}
