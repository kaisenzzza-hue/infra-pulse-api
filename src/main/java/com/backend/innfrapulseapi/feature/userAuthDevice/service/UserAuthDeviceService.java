package com.backend.innfrapulseapi.feature.userAuthDevice.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.userAuthDevice.model.UserAuthDevice;

import java.util.UUID;

public interface UserAuthDeviceService {
    UUID save(Headers headers, UserAuthDevice userAuthDeviceData);
}
