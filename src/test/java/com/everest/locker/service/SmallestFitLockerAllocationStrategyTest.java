package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.Size;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SmallestFitLockerAllocationStrategyTest {

    private final SmallestFitLockerAllocationStrategy strategy =
            new SmallestFitLockerAllocationStrategy();

    @Test
    void picksSmallestLockerThatFits() {
        Locker small = new Locker("S1", Size.SMALL);
        Locker medium = new Locker("M1", Size.MEDIUM);
        Locker large = new Locker("L1", Size.LARGE);

        Optional<Locker> chosen = strategy.select(
                List.of(large, medium, small), new Package(Size.SMALL, null));

        assertThat(chosen).contains(small);
    }

    @Test
    void picksLargerLockerIfSmallerDoesNotFit() {
        Locker small = new Locker("S1", Size.SMALL);
        Locker large = new Locker("L1", Size.LARGE);

        Optional<Locker> chosen = strategy.select(
                List.of(small, large), new Package(Size.MEDIUM, null));

        assertThat(chosen).contains(large);
    }

    @Test
    void returnsEmptyIfNoLockerFits() {
        Locker small1 = new Locker("S1", Size.SMALL);
        Locker small2 = new Locker("S2", Size.SMALL);

        Optional<Locker> chosen = strategy.select(
                List.of(small1, small2), new Package(Size.LARGE, null));

        assertThat(chosen).isEmpty();
    }

    @Test
    void ignoresOccupiedLockersEvenIfSizeFits() {
        Locker occupiedSmall = new Locker("S1", Size.SMALL);
        occupiedSmall.store(
                new Package(Size.SMALL, "a"),
                new PickupCode("CODE"),
                Instant.parse("2026-01-01T00:00:00Z"));
        Locker freeMedium = new Locker("M1", Size.MEDIUM);

        Optional<Locker> chosen = strategy.select(
                List.of(occupiedSmall, freeMedium), new Package(Size.SMALL, null));

        assertThat(chosen).contains(freeMedium);
    }

    @Test
    void breaksTieByLockerIdDeterministically() {
        Locker a = new Locker("SMALL-B", Size.SMALL);
        Locker b = new Locker("SMALL-A", Size.SMALL);

        Optional<Locker> chosen = strategy.select(
                List.of(a, b), new Package(Size.SMALL, null));

        assertThat(chosen).contains(b);
    }
}
