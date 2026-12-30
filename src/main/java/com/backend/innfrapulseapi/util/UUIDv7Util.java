package com.backend.innfrapulseapi.util;

import com.github.f4b6a3.uuid.UuidCreator;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class UUIDv7Util {

    /**
     * Generates a time-ordered UUIDv7 for high-performance PostgreSQL indexing.
     *
     * @return time-ordered UUIDv7
     */
    public static UUID generate() {
        return UuidCreator.getTimeOrderedEpoch();
    }

    /**
     * Generates a time-ordered UUIDv7 string.
     *
     * @return time-ordered UUIDv7 formatted as string
     */
    public static String generateString() {
        return UuidCreator.getTimeOrderedEpoch().toString();
    }
}
