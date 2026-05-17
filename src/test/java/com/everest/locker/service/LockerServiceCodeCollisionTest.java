package com.everest.locker.service;

import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.repository.InMemoryLockerRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that {@link LockerService#store(Package)} regenerates the pickup
 * code if the first attempt collides with an already-issued code, instead of
 * failing the request.
 */
class LockerServiceCodeCollisionTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void retriesUntilPickupCodeIsUnique() {
        InMemoryLockerRepository repo = new InMemoryLockerRepository();

        AtomicInteger calls = new AtomicInteger();
        // First two calls return "DUPE"; subsequent calls return unique codes.
        PickupCodeGenerator collidingThenUnique = () -> {
            int n = calls.incrementAndGet();
            return new PickupCode(n <= 2 ? "DUPE" : "UNIQUE-" + n);
        };

        LockerService service = new LockerService(
                repo,
                new SmallestFitLockerAllocationStrategy(),
                collidingThenUnique,
                new TieredStorageChargeCalculator(BigDecimal.ZERO),
                Clock.fixed(T0, ZoneOffset.UTC));
        service.createLocker(Size.SMALL);
        service.createLocker(Size.MEDIUM);

        StorageReceipt first = service.store(new Package(Size.SMALL, "alice"));
        StorageReceipt second = service.store(new Package(Size.SMALL, "bob"));

        assertThat(first.pickupCode()).isEqualTo(new PickupCode("DUPE"));
        assertThat(second.pickupCode().value()).startsWith("UNIQUE-");
        assertThat(calls.get()).isGreaterThanOrEqualTo(3);
    }
}
