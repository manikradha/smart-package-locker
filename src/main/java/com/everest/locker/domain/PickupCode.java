package com.everest.locker.domain;

import java.util.Objects;

/**
 * Value object representing a one-time pickup code shared with the customer
 * after a package is stored.
 *
 * <p>Treated as opaque by the rest of the system; only equality matters. Stored
 * as a {@code String} so generators may use UUIDs, numeric OTPs or any other
 * scheme.
 */
public final class PickupCode {

    private final String value;

    public PickupCode(String value) {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Pickup code must not be blank");
        }
        this.value = value;
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PickupCode)) return false;
        return value.equals(((PickupCode) o).value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
