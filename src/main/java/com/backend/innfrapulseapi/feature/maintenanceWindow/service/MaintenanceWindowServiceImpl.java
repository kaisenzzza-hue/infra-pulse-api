package com.backend.innfrapulseapi.feature.maintenanceWindow.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindow;
import com.backend.innfrapulseapi.feature.maintenanceWindow.repository.MaintenanceWindowDao;
import com.backend.innfrapulseapi.feature.maintenanceWindow.repository.MaintenanceWindowRepository;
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
public class MaintenanceWindowServiceImpl implements MaintenanceWindowService {

    private final MaintenanceWindowDao maintenanceWindowDao;
    private final MaintenanceWindowRepository maintenanceWindowRepository;
    private final MsgLocaleUtil msgLocaleUtil;

    @Override
    public Map<String, Object> getMaintenanceWindowList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? maintenanceWindowDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = maintenanceWindowDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, MaintenanceWindow window) {
        return maintenanceWindowRepository.save(window).getId();
    }

    @Transactional
    @Override
    public void cancel(Headers headers, UUID id) {
        MaintenanceWindow window = maintenanceWindowRepository.findByWindowId(id);
        if (window == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        window.setCancelledAt(OffsetDateTime.now());
        maintenanceWindowRepository.save(window);
    }
}
