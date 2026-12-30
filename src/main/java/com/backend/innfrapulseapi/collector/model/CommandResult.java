package com.backend.innfrapulseapi.collector.model;

public record CommandResult(
        String stdout,
        String stderr,
        Integer exitCode,
        long durationMillis
) {
}
