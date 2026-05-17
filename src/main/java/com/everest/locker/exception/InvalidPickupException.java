package com.everest.locker.exception;

/**
 * Thrown when a pickup attempt fails domain validation: the locker is empty,
 * or the pickup code does not match the package currently stored in the
 * locker.
 *
 * <p>A single exception type is used (rather than separate "empty locker" /
 * "wrong code" types) so that the system does not leak information about
 * <em>why</em> a pickup failed &mdash; this avoids helping an attacker
 * brute-force pickup codes.
 */
public class InvalidPickupException extends LockerException {
    public InvalidPickupException() {
        super("Invalid locker id or pickup code");
    }
}
