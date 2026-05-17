package com.everest.locker.service;

import com.everest.locker.domain.Package;
import com.everest.locker.domain.RetrievalReceipt;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.repository.InMemoryLockerRepository;
import com.everest.locker.repository.LockerRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static com.everest.locker.support.TestFixtures.codesInOrder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Level 3 acceptance tests: storage charges are calculated from the duration
 * the package spent in the locker and surfaced via the retrieval receipt.
 *
 * <p>The clock is driven by a small in-test mutable {@code MutableClock} so
 * we can move time forward without touching the system clock.
 */
class LockerServiceLevel3Test {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void retrievalReceiptContainsCorrectStorageCharge() {
        MutableClock clock = new MutableClock(T0);
        LockerService service = newServiceWith(clock, new BigDecimal("2"));
        service.createLocker(Size.SMALL);

        StorageReceipt stored = service.store(new Package(Size.SMALL, "alice"));

        // Move time forward 3 days.
        clock.advance(Duration.ofDays(3));

        RetrievalReceipt receipt = service.retrieve(stored.lockerId(), stored.pickupCode());

        assertThat(receipt.storedFor()).isEqualTo(Duration.ofDays(3));
        // 3 days in tier 1 at X=2 => 6
        assertThat(receipt.storageCharge()).isEqualByComparingTo("6");
    }

    @Test
    void chargeSpansAllThreeTiers() {
        MutableClock clock = new MutableClock(T0);
        LockerService service = newServiceWith(clock, new BigDecimal("1"));
        service.createLocker(Size.MEDIUM);

        StorageReceipt stored = service.store(new Package(Size.MEDIUM, "alice"));

        // 12 days: tier1=5, tier2=5, tier3=2 -> 5*1 + 5*2 + 2*3 = 21
        clock.advance(Duration.ofDays(12));

        RetrievalReceipt receipt = service.retrieve(stored.lockerId(), stored.pickupCode());

        assertThat(receipt.storageCharge()).isEqualByComparingTo("21");
    }

    @Test
    void shortPickupStillBilledForOneStartedDay() {
        MutableClock clock = new MutableClock(T0);
        LockerService service = newServiceWith(clock, new BigDecimal("5"));
        service.createLocker(Size.SMALL);

        StorageReceipt stored = service.store(new Package(Size.SMALL, "alice"));
        clock.advance(Duration.ofMinutes(15));

        RetrievalReceipt receipt = service.retrieve(stored.lockerId(), stored.pickupCode());

        assertThat(receipt.storageCharge()).isEqualByComparingTo("5");
    }

    private static LockerService newServiceWith(Clock clock, BigDecimal rate) {
        LockerRepository repository = new InMemoryLockerRepository();
        return new LockerService(
                repository,
                new SmallestFitLockerAllocationStrategy(),
                codesInOrder("CODE-1", "CODE-2", "CODE-3"),
                new TieredStorageChargeCalculator(rate),
                clock);
    }

    /** Minimal mutable clock used to drive Level 3 tests deterministically. */
    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
