package com.backend.innfrapulseapi.feature.alertRule.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.alertRule.model.*;
import com.backend.innfrapulseapi.feature.alertRule.repository.AlertRuleRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@RequiredArgsConstructor
public class AlertRuleUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final AlertRuleRepository alertRuleRepository;
    private final AlertRuleMapStruct alertRuleMapStruct;

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of("ar.id", "ar.rule_code", "ar.rule_name", "ar.metric_name", "ar.operator", "ar.threshold", "ar.severity", "ar.enabled"));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("ar.duration_seconds");
        fields.add("ar.description");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, AlertRuleFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("severity", filterDto != null ? filterDto.severity() : null);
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
                    case "durationSeconds" -> fields.add("ar.duration_seconds");
                    case "description" -> fields.add("ar.description");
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
                case "ruleCode" -> "ar.rule_code";
                case "severity" -> "ar.severity";
                case "createdAt" -> "ar.created_at";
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

    public void createValidation(Headers headers, AlertRuleCreateDto createDto) {
        if (alertRuleRepository.findByRuleCode(createDto.ruleCode().trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public void updateValidation(Headers headers, AlertRuleUpdateDto updateDto) {
        if (alertRuleRepository.findByAlertRuleId(updateDto.id()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (alertRuleRepository.findByRuleCode(updateDto.ruleCode().trim(), updateDto.id()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public AlertRule createDtoToAlertRule(AlertRuleCreateDto createDto) {
        return alertRuleMapStruct.createDtoToAlertRule(createDto);
    }

    public AlertRule updateDtoToAlertRule(AlertRuleUpdateDto updateDto) {
        return alertRuleMapStruct.updateDtoToAlertRule(updateDto);
    }

    public AlertRule data(Headers headers, AlertRule rule, Integer updateStatus) {
        UUID userId = headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null;
        if (updateStatus == 0) {
            rule.setId(UUIDv7Util.generate());
            rule.setRuleCode(rule.getRuleCode().trim());
            rule.setRuleName(rule.getRuleName().trim());
            rule.setDurationSeconds(rule.getDurationSeconds() != null ? rule.getDurationSeconds() : 300);
            rule.setEnabled(rule.getEnabled() == null || rule.getEnabled());
            rule.setScope(rule.getScope() != null ? rule.getScope() : Map.of());
            rule.setDeletedStatus(0);
            rule.setCreatedBy(userId);
            return rule;
        } else {
            AlertRule existing = alertRuleRepository.findByAlertRuleId(rule.getId());
            existing.setRuleCode(rule.getRuleCode().trim());
            existing.setRuleName(rule.getRuleName().trim());
            existing.setMetricName(rule.getMetricName());
            existing.setOperator(rule.getOperator());
            existing.setThreshold(rule.getThreshold());
            if (rule.getDurationSeconds() != null) existing.setDurationSeconds(rule.getDurationSeconds());
            existing.setSeverity(rule.getSeverity());
            if (rule.getScope() != null) existing.setScope(rule.getScope());
            if (rule.getEnabled() != null) existing.setEnabled(rule.getEnabled());
            existing.setDescription(rule.getDescription());
            existing.setUpdatedBy(userId);
            return existing;
        }
    }
}
