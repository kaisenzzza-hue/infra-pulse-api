package com.backend.innfrapulseapi.feature.auditLog.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.auditLog.model.AuditLog;
import com.backend.innfrapulseapi.feature.auditLog.repository.AuditLogDao;
import com.backend.innfrapulseapi.feature.auditLog.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogDao auditLogDao;
    private final AuditLogRepository auditLogRepository;

    public Map<String, Object> getAuditLogList(Headers headers, Map<String, Object> filter, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? auditLogDao.countListing(headers, filter, sorting) : 0;
        List<Map<String, Object>> items = auditLogDao.getList(headers, filter, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    public void record(Headers headers, String action, String resourceType, String resourceId, Map<String, Object> details) {
        AuditLog log = new AuditLog();
        String actor = (headers != null && headers.getOperatedBy() != null && headers.getOperatedBy().getUsername() != null)
                ? headers.getOperatedBy().getUsername()
                : "system";
        log.setActor(actor);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        if (headers != null && headers.getRequest() != null) {
            log.setSourceIp(headers.getRequest().getRemoteAddr());
        }
        log.setDetails(details != null ? details : Map.of());
        auditLogRepository.save(log);
    }
}
