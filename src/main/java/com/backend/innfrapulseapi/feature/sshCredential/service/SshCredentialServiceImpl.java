package com.backend.innfrapulseapi.feature.sshCredential.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.auditLog.service.AuditLogService;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredential;
import com.backend.innfrapulseapi.feature.sshCredential.repository.SshCredentialDao;
import com.backend.innfrapulseapi.feature.sshCredential.repository.SshCredentialRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SshCredentialServiceImpl implements SshCredentialService {

    private final SshCredentialDao sshCredentialDao;
    private final SshCredentialRepository sshCredentialRepository;
    private final AuditLogService auditLogService;
    private final MsgLocaleUtil msgLocaleUtil;

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? sshCredentialDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> list = sshCredentialDao.getListing(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, total > 0 ? total : list.size(), list);
    }

    @Override
    public Map<String, Object> getDetailById(Headers headers, UUID id) {
        Map<String, Object> detail = sshCredentialDao.getDetailById(headers, id);
        if (detail == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        return detail;
    }

    @Override
    @Transactional
    public UUID save(Headers headers, SshCredential credential) {
        boolean isNew = credential.getId() == null;
        SshCredential saved = sshCredentialRepository.save(credential);
        auditLogService.record(
                headers,
                isNew ? "SSH_CREDENTIAL_CREATE" : "SSH_CREDENTIAL_UPDATE",
                "SSH_CREDENTIAL",
                saved.getId().toString(),
                Map.of("credentialCode", saved.getCredentialCode(), "authType", saved.getAuthType())
        );
        return saved.getId();
    }

    @Override
    @Transactional
    public void delete(Headers headers, UUID id) {
        SshCredential existing = sshCredentialRepository.findActiveById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND")));
        existing.setDeletedStatus(1);
        existing.setUpdatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        existing.setUpdatedAt(OffsetDateTime.now());
        sshCredentialRepository.save(existing);
        auditLogService.record(
                headers,
                "SSH_CREDENTIAL_DELETE",
                "SSH_CREDENTIAL",
                existing.getId().toString(),
                Map.of("credentialCode", existing.getCredentialCode())
        );
    }
}
