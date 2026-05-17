package com.everest.locker.repository;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.Size;
import com.everest.locker.exception.InvalidPickupException;
import com.everest.locker.exception.LockerNotFoundException;
import com.everest.locker.exception.NoSuitableLockerException;
import com.everest.locker.service.SmallestFitLockerAllocationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryLockerRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private InMemoryLockerRepository repo;
    private SmallestFitLockerAllocationStrategy strategy;

    @BeforeEach
    void setUp() {
        repo = new InMemoryLockerRepository();
        strategy = new SmallestFitLockerAllocationStrategy();
    }

    @Test
    void savingDuplicateIdThrows() {
        repo.save(new Locker("A", Size.SMALL));
        assertThatThrownBy(() -> repo.save(new Locker("A", Size.LARGE)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByIdReturnsLocker() {
        Locker l = new Locker("A", Size.SMALL);
        repo.save(l);

        assertThat(repo.findById("A")).isEqualTo(l);
    }

    @Test
    void findByIdThrowsForUnknownId() {
        assertThatThrownBy(() -> repo.findById("missing"))
                .isInstanceOf(LockerNotFoundException.class);
    }

    @Test
    void findAllReturnsSnapshotOfAllLockers() {
        repo.save(new Locker("A", Size.SMALL));
        repo.save(new Locker("B", Size.MEDIUM));

        assertThat(repo.findAll())
                .extracting(Locker::id)
                .containsExactlyInAnyOrder("A", "B");
    }

    @Test
    void allocateAndStoreFailsWhenNoCandidate() {
        repo.save(new Locker("S", Size.SMALL));

        assertThatThrownBy(() -> repo.allocateAndStore(
                strategy,
                new Package(Size.LARGE, "alice"),
                new PickupCode("X"),
                NOW))
                .isInstanceOf(NoSuitableLockerException.class);
    }

    @Test
    void allocateAndStoreOccupiesLockerAtomically() {
        repo.save(new Locker("M", Size.MEDIUM));

        Locker chosen = repo.allocateAndStore(
                strategy,
                new Package(Size.SMALL, "alice"),
                new PickupCode("CODE"),
                NOW);

        assertThat(chosen.id()).isEqualTo("M");
        assertThat(repo.findById("M").isAvailable()).isFalse();
    }

    @Test
    void allocateAndStoreRejectsDuplicatePickupCode() {
        repo.save(new Locker("A", Size.MEDIUM));
        repo.save(new Locker("B", Size.MEDIUM));

        repo.allocateAndStore(
                strategy,
                new Package(Size.SMALL, "alice"),
                new PickupCode("DUPE"),
                NOW);

        assertThatThrownBy(() -> repo.allocateAndStore(
                strategy,
                new Package(Size.SMALL, "bob"),
                new PickupCode("DUPE"),
                NOW))
                .isInstanceOf(DuplicatePickupCodeException.class);
    }

    @Test
    void releasePackageReturnsCorrectTimingInfo() {
        Locker l = new Locker("A", Size.MEDIUM);
        repo.save(l);
        Instant stored = NOW;
        Instant released = NOW.plusSeconds(3600);
        repo.allocateAndStore(strategy,
                new Package(Size.SMALL, "alice"),
                new PickupCode("CODE"),
                stored);

        ReleaseResult result = repo.releasePackage("A", new PickupCode("CODE"), released);

        assertThat(result.lockerId()).isEqualTo("A");
        assertThat(result.storedAt()).isEqualTo(stored);
        assertThat(result.releasedAt()).isEqualTo(released);
        assertThat(result.storedFor().toSeconds()).isEqualTo(3600);
    }

    @Test
    void releaseWithWrongCodeThrows() {
        repo.save(new Locker("A", Size.SMALL));
        repo.allocateAndStore(strategy,
                new Package(Size.SMALL, "alice"),
                new PickupCode("CODE"),
                NOW);

        assertThatThrownBy(() ->
                repo.releasePackage("A", new PickupCode("OTHER"), NOW.plusSeconds(60)))
                .isInstanceOf(InvalidPickupException.class);
    }

    @Test
    void releaseFromEmptyLockerThrows() {
        repo.save(new Locker("A", Size.SMALL));

        assertThatThrownBy(() ->
                repo.releasePackage("A", new PickupCode("ANY"), NOW))
                .isInstanceOf(InvalidPickupException.class);
    }

    @Test
    void releaseFromMissingLockerThrows() {
        assertThatThrownBy(() ->
                repo.releasePackage("missing", new PickupCode("ANY"), NOW))
                .isInstanceOf(LockerNotFoundException.class);
    }
}
