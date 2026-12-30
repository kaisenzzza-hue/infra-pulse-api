package com.backend.innfrapulseapi.feature.incident.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.incident.model.IncidentFilterDto;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class IncidentUtil {

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of("i.id", "i.server_id", "i.title", "i.severity", "i.status", "i.version", "i.started_at"));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("i.assigned_to");
        fields.add("i.acknowledged_at");
        fields.add("i.resolved_at");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, IncidentFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("serverId", filterDto != null ? filterDto.serverId() : null);
        filter.put("severity", filterDto != null ? filterDto.severity() : null);
        filter.put("status", filterDto != null ? filterDto.status() : null);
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
                    case "assignedTo" -> fields.add("i.assigned_to");
                    case "acknowledgedAt" -> fields.add("i.acknowledged_at");
                    case "resolvedAt" -> fields.add("i.resolved_at");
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
                case "severity" -> "i.severity";
                case "status" -> "i.status";
                case "startedAt" -> "i.started_at";
                default -> null;
            };
            if (mapped != null) {
                Map<String, String> s = new LinkedHashMap<>();
                s.put("field", mapped);
                s.put("status", sort.getOrDefault("status", "desc"));
                validSorts.add(s);
            }
        }
        return validSorts;
    }

    public String resolveActor(Headers headers) {
        if (headers != null && headers.getOperatedBy() != null && headers.getOperatedBy().getUsername() != null) {
            return headers.getOperatedBy().getUsername();
        }
        return "system";
    }
}
