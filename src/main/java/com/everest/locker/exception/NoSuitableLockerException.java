package com.everest.locker.exception;

import com.everest.locker.domain.Size;

/**
 * Thrown when no available locker is large enough to accommodate an incoming
 * package.
 */
public class NoSuitableLockerException extends LockerException {
    public NoSuitableLockerException(Size packageSize) {
        super("No available locker can accommodate a package of size " + packageSize);
    }
}
