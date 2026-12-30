package com.backend.innfrapulseapi.feature.auth.model;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record TerminateDeviceDto(@NotNull List<UUID> userAuthDeviceIds) {
}
