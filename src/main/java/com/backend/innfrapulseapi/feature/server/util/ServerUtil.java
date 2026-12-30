package com.backend.innfrapulseapi.feature.server.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.monitoringTemplate.repository.MonitoringTemplateRepository;
import com.backend.innfrapulseapi.feature.server.model.*;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.feature.serverGroup.repository.ServerGroupRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class ServerUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerRepository serverRepository;
    private final ServerGroupRepository serverGroupRepository;
    private final MonitoringTemplateRepository monitoringTemplateRepository;
    private final ServerMapStruct serverMapStruct;

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of(
                "s.id", "s.server_code", "s.server_name",
                "host(s.vpn_ip) as vpn_ip", "s.environment", "s.status", "s.enabled"
        ));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("s.hostname");
        fields.add("s.operating_system");
        fields.add("s.location");
        fields.add("s.owner_team");
        fields.add("s.last_success_at");
        fields.add("s.group_id");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, ServerFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("groupId", filterDto != null ? filterDto.groupId() : null);
        filter.put("environment", filterDto != null ? filterDto.environment() : null);
        filter.put("status", filterDto != null ? filterDto.status() : null);
        filter.put("enabled", filterDto != null ? filterDto.enabled() : null);
        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", isAllRecord ? 0 : (pageSize != null && pageSize > 0 && pageSize < 501 ? pageSize : 25));
        return filter;
    }

    public List<String> generateListingFields(Headers headers, List<String> requestFields, List<Map<String, String>> sorting) {
        List<String> fields = listingDefaultFields();
        if (requestFields != null && !requestFields.isEmpty()) {
            if (requestFields.size() == 1 && "*".equals(requestFields.get(0))) {
                return listingAllFields();
            }
            for (String rf : requestFields) {
                switch (rf) {
                    case "hostname" -> fields.add("s.hostname");
                    case "operatingSystem" -> fields.add("s.operating_system");
                    case "location" -> fields.add("s.location");
                    case "ownerTeam" -> fields.add("s.owner_team");
                    case "lastSuccessAt" -> fields.add("s.last_success_at");
                    case "serverGroup" -> fields.add("s.group_id");
                    default -> { }
                }
            }
        }
        return fields.stream().distinct().toList();
    }

    public List<Map<String, String>> generateListingSorting(List<Map<String, String>> sorting) {
        List<Map<String, String>> validSorts = new ArrayList<>();
        if (sorting == null) return validSorts;
        for (Map<String, String> sort : sorting) {
            String field = sort.get("field");
            if (field == null) continue;
            String mapped = switch (field) {
                case "serverCode" -> "s.server_code";
                case "serverName" -> "s.server_name";
                case "environment" -> "s.environment";
                case "status" -> "s.status";
                case "createdAt" -> "s.created_at";
                default -> null;
            };
            if (mapped != null) {
                Map<String, String> s = new LinkedHashMap<>();
                s.put("field", mapped);
                s.put("status", sort.getOrDefault("status", "asc"));
                validSorts.add(s);
            }
        }
        return validSorts;
    }

    public void createValidation(Headers headers, ServerCreateDto createDto) {
        if (serverRepository.findByServerCode(createDto.serverCode().trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
        validateGroupAndTemplate(headers, createDto.groupId(), createDto.templateId());
    }

    public void updateValidation(Headers headers, ServerUpdateDto updateDto) {
        if (serverRepository.findByServerId(updateDto.id()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (serverRepository.findByServerCode(updateDto.serverCode().trim(), updateDto.id()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
        validateGroupAndTemplate(headers, updateDto.groupId(), updateDto.templateId());
    }

    private void validateGroupAndTemplate(Headers headers, UUID groupId, UUID templateId) {
        if (groupId != null && serverGroupRepository.findByServerGroupId(groupId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (templateId != null && monitoringTemplateRepository.findByTemplateId(templateId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
    }

    public Server createDtoToServer(ServerCreateDto createDto) {
        return serverMapStruct.serverCreateDtoToServer(createDto);
    }

    public Server updateDtoToServer(ServerUpdateDto updateDto) {
        return serverMapStruct.serverUpdateDtoToServer(updateDto);
    }

    public Server data(Headers headers, Server server, Integer updateStatus) {
        UUID userId = headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null;
        if (updateStatus == 0) {
            server.setId(UUIDv7Util.generate());
            server.setServerCode(server.getServerCode().trim());
            server.setServerName(server.getServerName().trim());
            server.setSshPort(server.getSshPort() != null ? server.getSshPort() : 22);
            server.setCollectionIntervalSeconds(server.getCollectionIntervalSeconds() != null ? server.getCollectionIntervalSeconds() : 60);
            server.setConnectTimeoutMs(server.getConnectTimeoutMs() != null ? server.getConnectTimeoutMs() : 5000);
            server.setCommandTimeoutMs(server.getCommandTimeoutMs() != null ? server.getCommandTimeoutMs() : 10000);
            boolean enabled = server.getEnabled() == null || server.getEnabled();
            server.setEnabled(enabled);
            server.setStatus(enabled ? "UNKNOWN" : "DISABLED");
            if (enabled) {
                server.setMonitoringEnabledAt(OffsetDateTime.now());
            }
            server.setTags(server.getTags() != null ? server.getTags() : Map.of());
            server.setInventory(server.getInventory() != null ? server.getInventory() : Map.of());
            server.setCheckOverrides(server.getCheckOverrides() != null ? server.getCheckOverrides() : Map.of());
            server.setDeletedStatus(0);
            server.setCreatedBy(userId);
            return server;
        } else {
            Server existing = serverRepository.findByServerId(server.getId());
            existing.setGroupId(server.getGroupId());
            existing.setTemplateId(server.getTemplateId());
            existing.setServerCode(server.getServerCode().trim());
            existing.setServerName(server.getServerName().trim());
            existing.setHostname(server.getHostname());
            existing.setVpnIp(server.getVpnIp());
            existing.setSshPort(server.getSshPort() != null ? server.getSshPort() : existing.getSshPort());
            existing.setEnvironment(server.getEnvironment());
            existing.setOperatingSystem(server.getOperatingSystem());
            existing.setLocation(server.getLocation());
            existing.setSshUsername(server.getSshUsername());
            existing.setCredentialReference(server.getCredentialReference());
            if (server.getCollectionIntervalSeconds() != null) existing.setCollectionIntervalSeconds(server.getCollectionIntervalSeconds());
            if (server.getConnectTimeoutMs() != null) existing.setConnectTimeoutMs(server.getConnectTimeoutMs());
            if (server.getCommandTimeoutMs() != null) existing.setCommandTimeoutMs(server.getCommandTimeoutMs());
            if (server.getEnabled() != null) {
                boolean wasEnabled = Boolean.TRUE.equals(existing.getEnabled());
                existing.setEnabled(server.getEnabled());
                if (!wasEnabled && server.getEnabled()) {
                    existing.setMonitoringEnabledAt(OffsetDateTime.now());
                    existing.setStatus("UNKNOWN");
                } else if (!server.getEnabled()) {
                    existing.setStatus("DISABLED");
                }
            }
            existing.setOwnerTeam(server.getOwnerTeam());
            if (server.getTags() != null) existing.setTags(server.getTags());
            if (server.getInventory() != null) existing.setInventory(server.getInventory());
            if (server.getCheckOverrides() != null) existing.setCheckOverrides(server.getCheckOverrides());
            existing.setUpdatedBy(userId);
            return existing;
        }
    }
}
