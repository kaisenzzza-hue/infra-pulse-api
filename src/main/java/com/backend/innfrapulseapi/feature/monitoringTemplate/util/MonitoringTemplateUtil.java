package com.backend.innfrapulseapi.feature.monitoringTemplate.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.monitoringTemplate.model.*;
import com.backend.innfrapulseapi.feature.monitoringTemplate.repository.MonitoringTemplateRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@RequiredArgsConstructor
public class MonitoringTemplateUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final MonitoringTemplateRepository monitoringTemplateRepository;

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of("mt.id", "mt.code", "mt.revision"));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("mt.parent_id");
        fields.add("mt.checks");
        fields.add("mt.created_at");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, MonitoringTemplateFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("code", filterDto != null ? filterDto.code() : null);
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
                    case "parentId" -> fields.add("mt.parent_id");
                    case "checks" -> fields.add("mt.checks");
                    case "createdAt" -> fields.add("mt.created_at");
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
                case "code" -> "mt.code";
                case "revision" -> "mt.revision";
                case "createdAt" -> "mt.created_at";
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

    public void createValidation(Headers headers, MonitoringTemplateCreateDto createDto) {
        if (createDto.parentId() != null && monitoringTemplateRepository.findByTemplateId(createDto.parentId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
    }

    public MonitoringTemplate data(Headers headers, MonitoringTemplateCreateDto createDto) {
        String code = createDto.code().trim();
        Integer maxRevision = monitoringTemplateRepository.findMaxRevisionByCode(code);
        int nextRevision = (maxRevision != null ? maxRevision : 0) + 1;

        MonitoringTemplate template = new MonitoringTemplate();
        template.setId(UUIDv7Util.generate());
        template.setCode(code);
        template.setRevision(nextRevision);
        template.setParentId(createDto.parentId());
        template.setChecks(createDto.checks() != null ? createDto.checks() : Map.of());
        template.setDeletedStatus(0);
        template.setCreatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        return template;
    }
}
