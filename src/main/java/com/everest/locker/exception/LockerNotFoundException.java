package com.everest.locker.exception;

/**
 * Thrown when an operation references a locker id that does not exist in the
 * system.
 */
public class LockerNotFoundException extends LockerException {
    public LockerNotFoundException(String lockerId) {
        super("Locker not found: " + lockerId);
    }
}
