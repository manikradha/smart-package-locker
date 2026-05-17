package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.RetrievalReceipt;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.exception.InvalidPickupException;
import com.everest.locker.exception.LockerNotFoundException;
import com.everest.locker.repository.InMemoryLockerRepository;
import com.everest.locker.repository.LockerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static com.everest.locker.support.TestFixtures.codesInOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Level 2 acceptance tests: retrieving a package using locker id + pickup
 * code, and the various failure modes.
 */
class LockerServiceLevel2Test {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private LockerRepository repository;
    private LockerService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryLockerRepository();
        service = new LockerService(
                repository,
                new SmallestFitLockerAllocationStrategy(),
                codesInOrder("CODE-1", "CODE-2", "CODE-3"),
                new TieredStorageChargeCalculator(BigDecimal.ZERO),
                Clock.fixed(T0, ZoneOffset.UTC));
        service.createLocker(Size.SMALL);
        service.createLocker(Size.MEDIUM);
    }

    @Test
    void retrievingValidStoreReturnsThePackage() {
        Package pkg = new Package(Size.SMALL, "alice");
        StorageReceipt receipt = service.store(pkg);

        RetrievalReceipt result = service.retrieve(receipt.lockerId(), receipt.pickupCode());

        assertThat(result.retrievedPackage()).isEqualTo(pkg);
        assertThat(result.lockerId()).isEqualTo(receipt.lockerId());
    }

    @Test
    void retrievalReleasesTheLocker() {
        StorageReceipt receipt = service.store(new Package(Size.SMALL, "alice"));

        service.retrieve(receipt.lockerId(), receipt.pickupCode());

        Locker locker = repository.findById(receipt.lockerId());
        assertThat(locker.isAvailable()).isTrue();
        assertThat(locker.storedPackage()).isEmpty();
    }

    @Test
    void retrievingAgainAfterReleaseFails() {
        StorageReceipt receipt = service.store(new Package(Size.SMALL, "alice"));
        service.retrieve(receipt.lockerId(), receipt.pickupCode());

        assertThatThrownBy(() -> service.retrieve(receipt.lockerId(), receipt.pickupCode()))
                .isInstanceOf(InvalidPickupException.class);
    }

    @Test
    void releasedLockerAcceptsNewPackages() {
        StorageReceipt first = service.store(new Package(Size.SMALL, "alice"));
        service.retrieve(first.lockerId(), first.pickupCode());

        StorageReceipt second = service.store(new Package(Size.SMALL, "bob"));

        assertThat(second.lockerId()).isEqualTo(first.lockerId());
        assertThat(second.pickupCode()).isNotEqualTo(first.pickupCode());
    }

    @Test
    void retrievingWithWrongCodeFails() {
        StorageReceipt receipt = service.store(new Package(Size.SMALL, "alice"));

        assertThatThrownBy(() -> service.retrieve(receipt.lockerId(), new PickupCode("WRONG")))
                .isInstanceOf(InvalidPickupException.class);
    }

    @Test
    void retrievingFromEmptyLockerFails() {
        assertThatThrownBy(() -> service.retrieve("SMALL-1", new PickupCode("ANY")))
                .isInstanceOf(InvalidPickupException.class);
    }

    @Test
    void retrievingFromUnknownLockerFails() {
        assertThatThrownBy(() -> service.retrieve("DOES-NOT-EXIST", new PickupCode("ANY")))
                .isInstanceOf(LockerNotFoundException.class);
    }

    @Test
    void retrievingFromWrongLockerWithCorrectCodeFails() {
        StorageReceipt receipt = service.store(new Package(Size.SMALL, "alice"));

        assertThatThrownBy(() ->
                service.retrieve("MEDIUM-1", receipt.pickupCode()))
                .isInstanceOf(InvalidPickupException.class);
    }
}
