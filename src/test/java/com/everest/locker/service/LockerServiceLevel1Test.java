package com.everest.locker.service;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.exception.NoSuitableLockerException;
import com.everest.locker.repository.InMemoryLockerRepository;
import com.everest.locker.repository.LockerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static com.everest.locker.support.TestFixtures.codesInOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Level 1 acceptance tests: configuring lockers, listing them, and storing
 * packages with smallest-fit allocation.
 */
class LockerServiceLevel1Test {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private LockerRepository repository;
    private LockerService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryLockerRepository();
        service = new LockerService(
                repository,
                new SmallestFitLockerAllocationStrategy(),
                codesInOrder("CODE-1", "CODE-2", "CODE-3", "CODE-4"),
                new TieredStorageChargeCalculator(BigDecimal.ONE),
                Clock.fixed(T0, ZoneOffset.UTC));
    }

    @Nested
    class LockerCreation {

        @Test
        void newSystemHasNoLockers() {
            assertThat(service.listLockers()).isEmpty();
        }

        @Test
        void canCreateLockersOfEachSize() {
            service.createLocker(Size.SMALL);
            service.createLocker(Size.MEDIUM);
            service.createLocker(Size.LARGE);

            assertThat(service.listLockers())
                    .extracting(Locker::size)
                    .containsExactly(Size.SMALL, Size.MEDIUM, Size.LARGE);
        }

        @Test
        void allNewLockersAreAvailable() {
            service.createLocker(Size.SMALL);
            service.createLocker(Size.LARGE);

            assertThat(service.listLockers())
                    .allMatch(Locker::isAvailable);
        }

        @Test
        void createdLockerHasReadableId() {
            Locker first = service.createLocker(Size.SMALL);
            Locker second = service.createLocker(Size.SMALL);

            assertThat(first.id()).isEqualTo("SMALL-1");
            assertThat(second.id()).isEqualTo("SMALL-2");
        }
    }

    @Nested
    class StoringPackages {

        @Test
        void storesPackageInSmallestFittingLocker() {
            service.createLocker(Size.LARGE);
            service.createLocker(Size.MEDIUM);
            service.createLocker(Size.SMALL);

            StorageReceipt receipt = service.store(new Package(Size.SMALL, "alice"));

            assertThat(receipt.lockerId()).isEqualTo("SMALL-1");
            assertThat(receipt.pickupCode()).isEqualTo(new PickupCode("CODE-1"));
            assertThat(receipt.storedAt()).isEqualTo(T0);
        }

        @Test
        void skipsTooSmallLockersAndUsesNextSize() {
            service.createLocker(Size.SMALL);
            service.createLocker(Size.LARGE);

            StorageReceipt receipt = service.store(new Package(Size.MEDIUM, "bob"));

            assertThat(receipt.lockerId()).isEqualTo("LARGE-1");
        }

        @Test
        void marksAllocatedLockerAsOccupied() {
            service.createLocker(Size.SMALL);
            service.store(new Package(Size.SMALL, "alice"));

            Locker locker = repository.findById("SMALL-1");
            assertThat(locker.isAvailable()).isFalse();
            assertThat(locker.storedPackage()).hasValueSatisfying(
                    pkg -> assertThat(pkg.recipient()).isEqualTo("alice"));
        }

        @Test
        void throwsWhenNoLockerCanFit() {
            service.createLocker(Size.SMALL);

            assertThatThrownBy(() -> service.store(new Package(Size.LARGE, "alice")))
                    .isInstanceOf(NoSuitableLockerException.class)
                    .hasMessageContaining("LARGE");
        }

        @Test
        void throwsWhenAllSuitableLockersAreOccupied() {
            service.createLocker(Size.MEDIUM);

            service.store(new Package(Size.MEDIUM, "alice"));

            assertThatThrownBy(() -> service.store(new Package(Size.MEDIUM, "bob")))
                    .isInstanceOf(NoSuitableLockerException.class);
        }

        @Test
        void generatesAUniquePickupCodePerStore() {
            service.createLocker(Size.MEDIUM);
            service.createLocker(Size.LARGE);

            StorageReceipt first = service.store(new Package(Size.SMALL, "alice"));
            StorageReceipt second = service.store(new Package(Size.SMALL, "bob"));

            assertThat(first.pickupCode()).isNotEqualTo(second.pickupCode());
        }
    }
}
