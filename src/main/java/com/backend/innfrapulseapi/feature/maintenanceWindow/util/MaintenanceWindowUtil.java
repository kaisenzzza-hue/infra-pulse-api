package com.backend.innfrapulseapi.feature.maintenanceWindow.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindow;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindowCreateDto;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindowFilterDto;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.feature.serverGroup.repository.ServerGroupRepository;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@RequiredArgsConstructor
public class MaintenanceWindowUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerRepository serverRepository;
    private final ServerGroupRepository serverGroupRepository;

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, MaintenanceWindowFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("serverId", filterDto != null ? filterDto.serverId() : null);
        filter.put("groupId", filterDto != null ? filterDto.groupId() : null);
        filter.put("activeOnly", filterDto != null ? filterDto.activeOnly() : null);
        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", isAllRecord ? 0 : (pageSize != null && pageSize > 0 && pageSize < 501 ? pageSize : 25));
        return filter;
    }

    public List<Map<String, String>> generateListingSorting(List<Map<String, String>> sorting) {
        List<Map<String, String>> validSorts = new ArrayList<>();
        if (sorting == null) return validSorts;
        for (Map<String, String> sort : sorting) {
            String field = sort.get("field");
            if ("startsAt".equals(field) || "endsAt".equals(field)) {
                Map<String, String> s = new LinkedHashMap<>();
                s.put("field", "startsAt".equals(field) ? "mw.starts_at" : "mw.ends_at");
                s.put("status", sort.getOrDefault("status", "desc"));
                validSorts.add(s);
            }
        }
        return validSorts;
    }

    public void createValidation(Headers headers, MaintenanceWindowCreateDto createDto) {
        boolean hasServer = createDto.serverId() != null;
        boolean hasGroup = createDto.groupId() != null;
        if (hasServer == hasGroup) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Specify exactly one of serverId or groupId");
        }
        if (!createDto.endsAt().isAfter(createDto.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
        }
        if (hasServer && serverRepository.findByServerId(createDto.serverId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (hasGroup && serverGroupRepository.findByServerGroupId(createDto.groupId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
    }

    public MaintenanceWindow data(Headers headers, MaintenanceWindowCreateDto createDto) {
        MaintenanceWindow mw = new MaintenanceWindow();
        mw.setId(UUIDv7Util.generate());
        mw.setServerId(createDto.serverId());
        mw.setGroupId(createDto.groupId());
        mw.setStartsAt(createDto.startsAt());
        mw.setEndsAt(createDto.endsAt());
        mw.setReason(createDto.reason().trim());
        String actor = (headers != null && headers.getOperatedBy() != null && headers.getOperatedBy().getUsername() != null)
                ? headers.getOperatedBy().getUsername()
                : "system";
        mw.setCreatedBy(actor);
        return mw;
    }
}
