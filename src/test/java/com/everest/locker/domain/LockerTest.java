package com.everest.locker.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LockerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void newLockerIsAvailable() {
        Locker locker = new Locker("L1", Size.MEDIUM);

        assertThat(locker.isAvailable()).isTrue();
        assertThat(locker.storedPackage()).isEmpty();
        assertThat(locker.pickupCode()).isEmpty();
        assertThat(locker.storedAt()).isEmpty();
    }

    @Test
    void canStoreReturnsFalseIfLockerOccupied() {
        Locker locker = new Locker("L1", Size.LARGE);
        locker.store(new Package(Size.SMALL, "alice"), new PickupCode("CODE"), NOW);

        assertThat(locker.canStore(new Package(Size.SMALL, "bob"))).isFalse();
    }

    @Test
    void canStoreReturnsFalseIfPackageTooLarge() {
        Locker locker = new Locker("L1", Size.SMALL);

        assertThat(locker.canStore(new Package(Size.LARGE, "alice"))).isFalse();
    }

    @Test
    void canStoreReturnsTrueWhenAvailableAndFitting() {
        Locker locker = new Locker("L1", Size.LARGE);

        assertThat(locker.canStore(new Package(Size.MEDIUM, "alice"))).isTrue();
    }

    @Test
    void storeRecordsPackageCodeAndTime() {
        Locker locker = new Locker("L1", Size.MEDIUM);
        Package pkg = new Package(Size.SMALL, "alice");
        PickupCode code = new PickupCode("ABC123");

        locker.store(pkg, code, NOW);

        assertThat(locker.isAvailable()).isFalse();
        assertThat(locker.storedPackage()).contains(pkg);
        assertThat(locker.pickupCode()).contains(code);
        assertThat(locker.storedAt()).contains(NOW);
    }

    @Test
    void storeRejectsPackageThatDoesNotFit() {
        Locker locker = new Locker("L1", Size.SMALL);

        assertThatThrownBy(() -> locker.store(
                new Package(Size.LARGE, null), new PickupCode("X"), NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void storeRejectsWhenAlreadyOccupied() {
        Locker locker = new Locker("L1", Size.MEDIUM);
        locker.store(new Package(Size.SMALL, "a"), new PickupCode("X"), NOW);

        assertThatThrownBy(() -> locker.store(
                new Package(Size.SMALL, "b"), new PickupCode("Y"), NOW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void releaseClearsPackageAndReturnsIt() {
        Locker locker = new Locker("L1", Size.MEDIUM);
        Package pkg = new Package(Size.SMALL, "alice");
        locker.store(pkg, new PickupCode("X"), NOW);

        Package released = locker.release();

        assertThat(released).isEqualTo(pkg);
        assertThat(locker.isAvailable()).isTrue();
        assertThat(locker.pickupCode()).isEmpty();
        assertThat(locker.storedAt()).isEmpty();
    }

    @Test
    void releaseOnEmptyLockerFails() {
        Locker locker = new Locker("L1", Size.MEDIUM);

        assertThatThrownBy(locker::release).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void equalityIsByIdOnly() {
        Locker a = new Locker("L1", Size.SMALL);
        Locker b = new Locker("L1", Size.LARGE);

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    }
}
