package com.everest.locker.exception;

/**
 * Base class for all domain-level exceptions thrown by the locker system.
 *
 * <p>Centralising the hierarchy lets callers (CLI, future REST controllers,
 * tests) catch a single supertype when they only care about
 * "the locker operation failed for a domain reason" without having to
 * enumerate every concrete failure mode.
 */
public abstract class LockerException extends RuntimeException {
    protected LockerException(String message) {
        super(message);
    }
}
