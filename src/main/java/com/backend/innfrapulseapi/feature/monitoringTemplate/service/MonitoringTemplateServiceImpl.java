package com.backend.innfrapulseapi.feature.monitoringTemplate.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.monitoringTemplate.model.MonitoringTemplate;
import com.backend.innfrapulseapi.feature.monitoringTemplate.repository.MonitoringTemplateDao;
import com.backend.innfrapulseapi.feature.monitoringTemplate.repository.MonitoringTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MonitoringTemplateServiceImpl implements MonitoringTemplateService {

    private final MonitoringTemplateDao monitoringTemplateDao;
    private final MonitoringTemplateRepository monitoringTemplateRepository;

    @Override
    public Map<String, Object> getTemplateList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? monitoringTemplateDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = monitoringTemplateDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByTemplateId(Headers headers, UUID id) {
        return monitoringTemplateDao.getDetailByTemplateId(headers, id, true);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, MonitoringTemplate template) {
        MonitoringTemplate saved = monitoringTemplateRepository.save(template);
        return saved.getId();
    }
}
