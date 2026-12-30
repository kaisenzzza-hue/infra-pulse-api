package com.backend.innfrapulseapi.feature.userAuthDevice.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.userAuthDevice.model.UserAuthDevice;
import com.backend.innfrapulseapi.feature.userAuthDevice.repository.UserAuthDeviceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserAuthDeviceServiceImpl implements UserAuthDeviceService{

    private final UserAuthDeviceRepository userAuthDeviceRepository;
    @Override
    public UUID save(Headers headers, UserAuthDevice userAuthDeviceData) {
        return userAuthDeviceRepository.save(userAuthDeviceData).getUserAuthDeviceId();
    }
}
