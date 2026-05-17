package com.everest.locker.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * A package being delivered into the locker system.
 *
 * <p>Immutable value object. A package is identified by its {@code id} which is
 * generated automatically if not supplied. Equality is based on {@code id} only;
 * two packages with the same id are treated as the same package even if other
 * metadata differs.
 */
public final class Package {

    private final String id;
    private final Size size;
    private final String recipient;

    /**
     * Convenience constructor that auto-generates an id.
     *
     * @param size      package size, required
     * @param recipient free-form recipient identifier (name, email, phone, ...),
     *                  may be {@code null} or blank if not tracked
     */
    public Package(Size size, String recipient) {
        this(UUID.randomUUID().toString(), size, recipient);
    }

    public Package(String id, Size size, String recipient) {
        this.id = Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Package id must not be blank");
        }
        this.size = Objects.requireNonNull(size, "size");
        this.recipient = recipient;
    }

    public String id() {
        return id;
    }

    public Size size() {
        return size;
    }

    public String recipient() {
        return recipient;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Package)) return false;
        Package other = (Package) o;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Package{id=" + id + ", size=" + size + ", recipient=" + recipient + "}";
    }
}
