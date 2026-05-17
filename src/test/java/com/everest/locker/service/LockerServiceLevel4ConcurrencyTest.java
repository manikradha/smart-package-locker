package com.everest.locker.service;

import com.everest.locker.domain.Package;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.exception.NoSuitableLockerException;
import com.everest.locker.repository.InMemoryLockerRepository;
import com.everest.locker.repository.LockerRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Level 4: many delivery agents try to store packages simultaneously.
 *
 * <p>The contract is:
 * <ul>
 *   <li>A locker is given to at most one package at a time,</li>
 *   <li>Two requests never receive the same locker,</li>
 *   <li>Once available lockers are exhausted, the remaining requests fail
 *       with {@link NoSuitableLockerException}.</li>
 * </ul>
 */
class LockerServiceLevel4ConcurrencyTest {

    @Test
    void manyConcurrentStoresAllocateDistinctLockers() throws Exception {
        int lockerCount = 50;
        int agentCount = 200;

        LockerRepository repository = new InMemoryLockerRepository();
        LockerService service = new LockerService(
                repository,
                new SmallestFitLockerAllocationStrategy(),
                () -> new com.everest.locker.domain.PickupCode(
                        UUID.randomUUID().toString()),
                new TieredStorageChargeCalculator(BigDecimal.ZERO),
                Clock.systemUTC());

        IntStream.range(0, lockerCount).forEach(i -> service.createLocker(Size.MEDIUM));

        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);

        List<Callable<StorageReceipt>> tasks = IntStream.range(0, agentCount)
                .<Callable<StorageReceipt>>mapToObj(i -> () -> {
                    start.await();
                    return service.store(new Package(Size.SMALL, "agent-" + i));
                })
                .collect(Collectors.toList());

        try {
            List<Future<StorageReceipt>> futures = tasks.stream()
                    .map(pool::submit)
                    .collect(Collectors.toList());
            start.countDown();

            int successes = 0;
            int capacityErrors = 0;
            Set<String> seenLockerIds = new HashSet<>();
            Set<String> seenPickupCodes = new HashSet<>();

            for (Future<StorageReceipt> future : futures) {
                try {
                    StorageReceipt r = future.get(10, TimeUnit.SECONDS);
                    successes++;
                    assertThat(seenLockerIds.add(r.lockerId()))
                            .as("locker id %s was allocated twice", r.lockerId())
                            .isTrue();
                    assertThat(seenPickupCodes.add(r.pickupCode().value()))
                            .as("pickup code was reused across stores")
                            .isTrue();
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof NoSuitableLockerException) {
                        capacityErrors++;
                    } else {
                        throw ex;
                    }
                }
            }

            assertThat(successes).isEqualTo(lockerCount);
            assertThat(capacityErrors).isEqualTo(agentCount - lockerCount);
            assertThat(repository.findAll()).allMatch(l -> !l.isAvailable());
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
