package com.backend.innfrapulseapi.feature.auth.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.auth.model.ChangePasswordDto;
import com.backend.innfrapulseapi.feature.auth.model.LoginDto;
import com.backend.innfrapulseapi.feature.auth.model.ReLoginDto;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ported from monolith app/auth/service/AuthService.java.
 *
 * The contract is unchanged. The implementation swaps the monolith's Spring Security
 * authentication (DaoAuthenticationProvider / JwtAuthenticationProvider) for the
 * identity-service PasswordUtil (BCrypt) + JwtUtil.
 */
public interface AuthService {

    Map<String, Object> login(Headers headers, LoginDto loginDto);

    Map<String, Object> reLogin(Headers headers, ReLoginDto reLoginDto);

    void logout(Headers headers);

    Map<String, Object> getProfile(Headers headers);

    Map<String, Object> changePasswordKeepLogin(Headers headers, ChangePasswordDto changePasswordDto);

    void changePassword(Headers headers, ChangePasswordDto changePasswordDto, UserAuth userAuth);

    Map<String, Object> getDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    void terminateDevice(Headers headers, List<UUID> userAuthDeviceIds);

    void authenticated(Headers headers);
}
