package com.everest.locker.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A single physical locker.
 *
 * <p>The locker is a mutable aggregate: it can transition between
 * <em>available</em> and <em>occupied</em>, and remembers the package it
 * currently holds together with the moment it was stored (used for storage
 * charges).
 *
 * <p>This class is intentionally not thread-safe on its own &mdash;
 * concurrency control lives one level up in the repository so that the
 * critical section also covers the search for a suitable locker. Doing it
 * here would not be sufficient.
 */
public final class Locker {

    private final String id;
    private final Size size;

    private Package storedPackage;
    private PickupCode pickupCode;
    private Instant storedAt;

    public Locker(String id, Size size) {
        this.id = Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Locker id must not be blank");
        }
        this.size = Objects.requireNonNull(size, "size");
    }

    public String id() {
        return id;
    }

    public Size size() {
        return size;
    }

    public boolean isAvailable() {
        return storedPackage == null;
    }

    public boolean canStore(Package pkg) {
        Objects.requireNonNull(pkg, "pkg");
        return isAvailable() && size.canFit(pkg.size());
    }

    public Optional<Package> storedPackage() {
        return Optional.ofNullable(storedPackage);
    }

    public Optional<PickupCode> pickupCode() {
        return Optional.ofNullable(pickupCode);
    }

    public Optional<Instant> storedAt() {
        return Optional.ofNullable(storedAt);
    }

    /**
     * Store a package in this locker.
     *
     * @throws IllegalStateException    if the locker already holds a package
     * @throws IllegalArgumentException if the package does not fit in this locker
     */
    public void store(Package pkg, PickupCode code, Instant when) {
        Objects.requireNonNull(pkg, "pkg");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(when, "when");
        if (!isAvailable()) {
            throw new IllegalStateException("Locker " + id + " is already occupied");
        }
        if (!size.canFit(pkg.size())) {
            throw new IllegalArgumentException(
                    "Package of size " + pkg.size() + " does not fit in locker of size " + size);
        }
        this.storedPackage = pkg;
        this.pickupCode = code;
        this.storedAt = when;
    }

    /**
     * Remove the currently stored package, releasing the locker.
     *
     * @return the package that was stored
     * @throws IllegalStateException if the locker is currently empty
     */
    public Package release() {
        if (isAvailable()) {
            throw new IllegalStateException("Locker " + id + " is empty");
        }
        Package released = this.storedPackage;
        this.storedPackage = null;
        this.pickupCode = null;
        this.storedAt = null;
        return released;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Locker)) return false;
        return id.equals(((Locker) o).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Locker{id=" + id + ", size=" + size + ", available=" + isAvailable() + "}";
    }
}
