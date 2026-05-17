package com.everest.locker.service;

import com.everest.locker.domain.PickupCode;

import java.security.SecureRandom;

/**
 * Default {@link PickupCodeGenerator} producing 8-character alphanumeric codes
 * backed by {@link SecureRandom}.
 *
 * <p>8 characters from a 32-symbol alphabet give roughly 10^12 possibilities,
 * which is enough for a locker station where collisions are also detected by
 * the repository and retried by the service.
 */
public final class RandomPickupCodeGenerator implements PickupCodeGenerator {

    /** Crockford-style alphabet: omits the visually ambiguous I, L, O and U. */
    private static final char[] ALPHABET =
            "ABCDEFGHJKMNPQRSTVWXYZ23456789".toCharArray();

    private static final int DEFAULT_LENGTH = 8;

    private final SecureRandom random;
    private final int length;

    public RandomPickupCodeGenerator() {
        this(new SecureRandom(), DEFAULT_LENGTH);
    }

    RandomPickupCodeGenerator(SecureRandom random, int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("length must be positive");
        }
        this.random = random;
        this.length = length;
    }

    @Override
    public PickupCode generate() {
        char[] buffer = new char[length];
        for (int i = 0; i < length; i++) {
            buffer[i] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new PickupCode(new String(buffer));
    }
}
