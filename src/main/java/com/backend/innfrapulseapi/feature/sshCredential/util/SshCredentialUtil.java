package com.backend.innfrapulseapi.feature.sshCredential.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredential;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredentialCreateDto;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredentialFilterDto;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredentialUpdateDto;
import com.backend.innfrapulseapi.feature.sshCredential.repository.SshCredentialRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SshCredentialUtil {

    private final SshCredentialRepository sshCredentialRepository;
    private final AppUtil appUtil;
    private final MsgLocaleUtil msgLocaleUtil;

    public Map<String, Object> generateListingFilter(Integer pageNum, Integer pageSize, boolean isSelection, SshCredentialFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", isSelection ? 100 : (pageSize != null && pageSize > 0 ? pageSize : 20));
        if (filterDto != null) {
            filter.put("search", filterDto.search());
            filter.put("authType", filterDto.authType());
            filter.put("enabled", isSelection ? Boolean.TRUE : filterDto.enabled());
        } else if (isSelection) {
            filter.put("enabled", Boolean.TRUE);
        }
        return filter;
    }

    public void createValidation(Headers headers, SshCredentialCreateDto dto) {
        Optional<SshCredential> duplicate = sshCredentialRepository.findActiveByCode(dto.credentialCode().trim());
        if (duplicate.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Credential code already exists: " + dto.credentialCode());
        }
        validateSecretPresence(dto.authType(), dto.privateKeyPath(), dto.privateKeyContent(), dto.password(), true);
    }

    public void updateValidation(Headers headers, SshCredentialUpdateDto dto) {
        SshCredential existing = sshCredentialRepository.findActiveById(dto.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND")));

        Optional<SshCredential> duplicate = sshCredentialRepository.findActiveByCode(dto.credentialCode().trim());
        if (duplicate.isPresent() && !duplicate.get().getId().equals(existing.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Credential code already exists: " + dto.credentialCode());
        }
    }

    private void validateSecretPresence(String authType, String keyPath, String keyContent, String password, boolean isCreate) {
        if (!isCreate) return;
        if ("PASSWORD".equals(authType) && StringUtils.isBlank(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required for PASSWORD authentication");
        }
        if ("PRIVATE_KEY".equals(authType) && StringUtils.isBlank(keyPath) && StringUtils.isBlank(keyContent)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide either a Private Key Path or Private Key Content");
        }
    }

    public SshCredential buildCreateEntity(Headers headers, SshCredentialCreateDto dto) {
        SshCredential c = new SshCredential();
        OffsetDateTime now = OffsetDateTime.now();
        UUID userId = headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null;

        c.setCredentialCode(dto.credentialCode().trim());
        c.setCredentialName(dto.credentialName().trim());
        c.setAuthType(dto.authType());
        c.setPrivateKeyPath(StringUtils.trimToNull(dto.privateKeyPath()));
        c.setPrivateKeyContentEncrypted(StringUtils.isNotBlank(dto.privateKeyContent()) ? appUtil.aesEncrypt(dto.privateKeyContent().trim()) : null);
        c.setPassphraseEncrypted(StringUtils.isNotBlank(dto.passphrase()) ? appUtil.aesEncrypt(dto.passphrase()) : null);
        c.setPasswordEncrypted(StringUtils.isNotBlank(dto.password()) ? appUtil.aesEncrypt(dto.password()) : null);
        c.setDescription(StringUtils.trimToNull(dto.description()));
        c.setEnabled(dto.enabled() != null ? dto.enabled() : Boolean.TRUE);
        c.setDeletedStatus(0);
        c.setCreatedBy(userId);
        c.setUpdatedBy(userId);
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        return c;
    }

    public SshCredential buildUpdateEntity(Headers headers, SshCredentialUpdateDto dto) {
        SshCredential existing = sshCredentialRepository.findActiveById(dto.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND")));

        UUID userId = headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null;
        existing.setCredentialCode(dto.credentialCode().trim());
        existing.setCredentialName(dto.credentialName().trim());
        existing.setAuthType(dto.authType());
        existing.setPrivateKeyPath(StringUtils.trimToNull(dto.privateKeyPath()));
        if (StringUtils.isNotBlank(dto.privateKeyContent())) {
            existing.setPrivateKeyContentEncrypted(appUtil.aesEncrypt(dto.privateKeyContent().trim()));
        }
        if (StringUtils.isNotBlank(dto.passphrase())) {
            existing.setPassphraseEncrypted(appUtil.aesEncrypt(dto.passphrase()));
        }
        if (StringUtils.isNotBlank(dto.password())) {
            existing.setPasswordEncrypted(appUtil.aesEncrypt(dto.password()));
        }
        existing.setDescription(StringUtils.trimToNull(dto.description()));
        if (dto.enabled() != null) {
            existing.setEnabled(dto.enabled());
        }
        existing.setUpdatedBy(userId);
        existing.setUpdatedAt(OffsetDateTime.now());
        return existing;
    }
}
