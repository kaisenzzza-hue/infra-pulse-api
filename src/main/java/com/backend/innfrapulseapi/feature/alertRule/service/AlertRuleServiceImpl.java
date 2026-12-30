package com.backend.innfrapulseapi.feature.alertRule.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.alertRule.model.AlertRule;
import com.backend.innfrapulseapi.feature.alertRule.repository.AlertRuleDao;
import com.backend.innfrapulseapi.feature.alertRule.repository.AlertRuleRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertRuleServiceImpl implements AlertRuleService {

    private final AlertRuleDao alertRuleDao;
    private final AlertRuleRepository alertRuleRepository;
    private final MsgLocaleUtil msgLocaleUtil;

    @Override
    public Map<String, Object> getAlertRuleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? alertRuleDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = alertRuleDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByAlertRuleId(Headers headers, UUID id) {
        return alertRuleDao.getDetailByAlertRuleId(headers, id, true);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, AlertRule rule) {
        return alertRuleRepository.save(rule).getId();
    }

    @Transactional
    @Override
    public void updateStatus(Headers headers, UUID id, boolean enabled) {
        AlertRule rule = alertRuleRepository.findByAlertRuleId(id);
        if (rule == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        rule.setEnabled(enabled);
        rule.setUpdatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        alertRuleRepository.save(rule);
    }
}
