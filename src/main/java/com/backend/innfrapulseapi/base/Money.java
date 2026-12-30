package com.backend.innfrapulseapi.base;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Exact monetary value representation in minor currency units (e.g., cents for USD, riel for KHR).
 * Floating points are strictly prohibited.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Money(
        Long amountMinor,
        String currency
) {
    public Money {
        if (amountMinor == null || amountMinor < 0) {
            throw new IllegalArgumentException("amountMinor must be non-negative");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency must not be empty");
        }
    }

    public static Money ofUsd(Long amountMinor) {
        return new Money(amountMinor, "USD");
    }

    public static Money ofKhr(Long amountMinor) {
        return new Money(amountMinor, "KHR");
    }
}
