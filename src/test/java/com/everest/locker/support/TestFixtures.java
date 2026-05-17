package com.everest.locker.support;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.Size;
import com.everest.locker.service.PickupCodeGenerator;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Small helpers shared across tests to keep individual test classes
 * focused on the behaviour they exercise.
 */
public final class TestFixtures {

    private TestFixtures() {
    }

    /**
     * Creates a locker with id {@code <SIZE>-<n>} where {@code n} is a per-VM
     * counter, so callers don't need to invent unique ids when they just
     * want "some locker of this size".
     */
    public static Locker someLocker(Size size) {
        long id = LOCKER_ID_COUNTER.incrementAndGet();
        return new Locker(size + "-" + id, size);
    }

    /**
     * Pickup code generator that returns the given codes in order, then
     * throws once exhausted. Useful for asserting on exact code values and
     * for simulating collision-then-success retry behaviour.
     */
    public static PickupCodeGenerator codesInOrder(String... codes) {
        Deque<String> queue = new ArrayDeque<>(Arrays.asList(codes));
        return () -> {
            String next = queue.poll();
            if (next == null) {
                throw new IllegalStateException("Test generator exhausted");
            }
            return new PickupCode(next);
        };
    }

    private static final AtomicLong LOCKER_ID_COUNTER = new AtomicLong(0);
}
