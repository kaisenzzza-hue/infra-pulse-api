package com.backend.innfrapulseapi.feature.server.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.monitoringTemplate.model.MonitoringTemplate;
import com.backend.innfrapulseapi.feature.monitoringTemplate.repository.MonitoringTemplateRepository;
import com.backend.innfrapulseapi.feature.server.model.Server;
import com.backend.innfrapulseapi.feature.server.repository.ServerDao;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServerServiceImpl implements ServerService {

    private final ServerDao serverDao;
    private final ServerRepository serverRepository;
    private final MonitoringTemplateRepository monitoringTemplateRepository;
    private final MsgLocaleUtil msgLocaleUtil;

    @Override
    public Map<String, Object> getServerList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? serverDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = serverDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByServerId(Headers headers, UUID id) {
        return serverDao.getDetailByServerId(headers, id, true);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, Server server) {
        Server saved = serverRepository.save(server);
        return saved.getId();
    }

    @Transactional
    @Override
    public void updateStatus(Headers headers, UUID id, boolean enabled) {
        Server server = serverRepository.findByServerId(id);
        if (server == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        server.setEnabled(enabled);
        if (enabled) {
            server.setMonitoringEnabledAt(OffsetDateTime.now());
            server.setStatus("UNKNOWN");
        } else {
            server.setStatus("DISABLED");
        }
        server.setUpdatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        serverRepository.save(server);
    }

    @Transactional
    @Override
    public void decommission(Headers headers, UUID id) {
        Server server = serverRepository.findByServerId(id);
        if (server == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        server.setEnabled(false);
        server.setStatus("DISABLED");
        server.setDeletedStatus(1);
        server.setDecommissionedAt(OffsetDateTime.now());
        server.setUpdatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        serverRepository.save(server);
    }

    @Override
    public List<Map<String, Object>> getCollectionHistory(Headers headers, UUID id, int limit) {
        if (serverRepository.findByServerId(id) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        return serverDao.getCollectionHistory(headers, id, limit);
    }

    @Override
    public Map<String, Object> getEffectiveConfig(Headers headers, UUID id) {
        Server server = serverRepository.findByServerId(id);
        if (server == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        Map<String, Object> inheritedChecks = new LinkedHashMap<>();
        String templateCode = null;
        Integer templateRevision = null;
        if (server.getTemplateId() != null) {
            MonitoringTemplate tmpl = monitoringTemplateRepository.findByTemplateId(server.getTemplateId());
            if (tmpl != null) {
                templateCode = tmpl.getCode();
                templateRevision = tmpl.getRevision();
                if (tmpl.getChecks() != null) {
                    inheritedChecks.putAll(tmpl.getChecks());
                }
            }
        }
        Map<String, Object> effective = new LinkedHashMap<>(inheritedChecks);
        if (server.getCheckOverrides() != null) {
            effective.putAll(server.getCheckOverrides());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serverId", server.getId());
        result.put("templateCode", templateCode);
        result.put("templateRevision", templateRevision);
        result.put("collectionIntervalSeconds", server.getCollectionIntervalSeconds());
        result.put("inheritedChecks", inheritedChecks);
        result.put("overrides", server.getCheckOverrides() != null ? server.getCheckOverrides() : Map.of());
        result.put("effectiveChecks", effective);
        return result;
    }
}
