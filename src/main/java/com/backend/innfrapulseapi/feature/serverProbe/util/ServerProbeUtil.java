package com.backend.innfrapulseapi.feature.serverProbe.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.feature.serverProbe.model.*;
import com.backend.innfrapulseapi.feature.serverProbe.repository.ServerProbeRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ServerProbeUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerRepository serverRepository;
    private final ServerProbeRepository serverProbeRepository;
    private final ServerProbeMapStruct serverProbeMapStruct;

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of("sp.id", "sp.server_id", "sp.probe_code", "sp.probe_type", "sp.target", "sp.enabled"));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("sp.interval_seconds");
        fields.add("sp.timeout_ms");
        fields.add("sp.expectations");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, ServerProbeFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("serverId", filterDto != null ? filterDto.serverId() : null);
        filter.put("probeType", filterDto != null ? filterDto.probeType() : null);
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
                    case "intervalSeconds" -> fields.add("sp.interval_seconds");
                    case "timeoutMs" -> fields.add("sp.timeout_ms");
                    case "expectations" -> fields.add("sp.expectations");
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
                case "probeCode" -> "sp.probe_code";
                case "probeType" -> "sp.probe_type";
                case "createdAt" -> "sp.created_at";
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

    public void createValidation(Headers headers, ServerProbeCreateDto createDto) {
        if (serverRepository.findByServerId(createDto.serverId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (serverProbeRepository.findByServerIdAndProbeCode(createDto.serverId(), createDto.probeCode().trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public void updateValidation(Headers headers, ServerProbeUpdateDto updateDto) {
        if (serverProbeRepository.findByProbeId(updateDto.id()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (serverRepository.findByServerId(updateDto.serverId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (serverProbeRepository.findByServerIdAndProbeCode(updateDto.serverId(), updateDto.probeCode().trim(), updateDto.id()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public ServerProbe createDtoToServerProbe(ServerProbeCreateDto createDto) {
        return serverProbeMapStruct.createDtoToServerProbe(createDto);
    }

    public ServerProbe updateDtoToServerProbe(ServerProbeUpdateDto updateDto) {
        return serverProbeMapStruct.updateDtoToServerProbe(updateDto);
    }

    public ServerProbe data(Headers headers, ServerProbe probe, Integer updateStatus) {
        UUID userId = headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null;
        if (updateStatus == 0) {
            probe.setId(UUIDv7Util.generate());
            probe.setProbeCode(probe.getProbeCode().trim());
            probe.setIntervalSeconds(probe.getIntervalSeconds() != null ? probe.getIntervalSeconds() : 60);
            probe.setTimeoutMs(probe.getTimeoutMs() != null ? probe.getTimeoutMs() : 5000);
            probe.setEnabled(probe.getEnabled() == null || probe.getEnabled());
            probe.setExpectations(probe.getExpectations() != null ? probe.getExpectations() : Map.of());
            probe.setDeletedStatus(0);
            probe.setCreatedBy(userId);
            return probe;
        } else {
            ServerProbe existing = serverProbeRepository.findByProbeId(probe.getId());
            existing.setServerId(probe.getServerId());
            existing.setProbeCode(probe.getProbeCode().trim());
            existing.setProbeType(probe.getProbeType());
            existing.setTarget(probe.getTarget());
            if (probe.getIntervalSeconds() != null) existing.setIntervalSeconds(probe.getIntervalSeconds());
            if (probe.getTimeoutMs() != null) existing.setTimeoutMs(probe.getTimeoutMs());
            if (probe.getEnabled() != null) existing.setEnabled(probe.getEnabled());
            if (probe.getExpectations() != null) existing.setExpectations(probe.getExpectations());
            existing.setUpdatedBy(userId);
            return existing;
        }
    }
}
