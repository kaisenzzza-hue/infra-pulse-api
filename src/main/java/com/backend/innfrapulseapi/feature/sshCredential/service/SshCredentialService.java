package com.backend.innfrapulseapi.feature.sshCredential.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredential;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface SshCredentialService {

    Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailById(Headers headers, UUID id);

    UUID save(Headers headers, SshCredential credential);

    void delete(Headers headers, UUID id);
}
