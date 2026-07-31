package com.mumeom.backend.common.id;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * char(26) 기본키 생성기 (ULID: timestamp 48bit + randomness 80bit, Crockford Base32).
 * 스키마의 모든 *_id 컬럼은 이 형식을 따른다.
 */
public final class Ulid {

    private static final char[] ENCODING = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final int MASK = 0x1F;
    private static final int TIME_LEN = 10;
    private static final int RANDOM_LEN = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Ulid() {
    }

    public static String generate() {
        return generate(Instant.now().toEpochMilli());
    }

    static String generate(long timestampMillis) {
        char[] chars = new char[TIME_LEN + RANDOM_LEN];
        long time = timestampMillis;
        for (int i = TIME_LEN - 1; i >= 0; i--) {
            chars[i] = ENCODING[(int) (time & MASK)];
            time >>>= 5;
        }
        byte[] randomBytes = new byte[RANDOM_LEN];
        RANDOM.nextBytes(randomBytes);
        for (int i = 0; i < RANDOM_LEN; i++) {
            chars[TIME_LEN + i] = ENCODING[randomBytes[i] & MASK];
        }
        return new String(chars);
    }
}
