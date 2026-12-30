package com.backend.innfrapulseapi.feature.serverGroup.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.serverGroup.model.*;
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
public class ServerGroupUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerGroupRepository serverGroupRepository;
    private final ServerGroupMapStruct serverGroupMapStruct;

    private List<String> listingDefaultFields() {
        return new ArrayList<>(List.of("sg.id", "sg.group_code", "sg.group_name"));
    }

    private List<String> listingAllFields() {
        List<String> fields = listingDefaultFields();
        fields.add("sg.description");
        fields.add("sg.enable_status");
        fields.add("sg.created_at");
        fields.add("sg.updated_at");
        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, ServerGroupFilterDto filterDto) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("excludeServerGroupIds", filterDto != null && filterDto.excludeServerGroupIds() != null ? filterDto.excludeServerGroupIds() : new ArrayList<>());
        filter.put("groupCode", filterDto != null ? filterDto.groupCode() : null);
        filter.put("groupName", filterDto != null ? filterDto.groupName() : null);
        filter.put("enableStatus", filterDto != null ? filterDto.enableStatus() : null);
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
                    case "description" -> fields.add("sg.description");
                    case "enableStatus" -> fields.add("sg.enable_status");
                    case "createdAt" -> fields.add("sg.created_at");
                    case "updatedAt" -> fields.add("sg.updated_at");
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
                case "groupCode" -> "sg.group_code";
                case "groupName" -> "sg.group_name";
                case "createdAt" -> "sg.created_at";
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

    public void createValidation(Headers headers, ServerGroupCreateDto createDto) {
        if (serverGroupRepository.findByGroupCode(createDto.groupCode().trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public void updateValidation(Headers headers, ServerGroupUpdateDto updateDto) {
        ServerGroup existing = serverGroupRepository.findByServerGroupId(updateDto.id());
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (serverGroupRepository.findByGroupCode(updateDto.groupCode().trim(), updateDto.id()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_ALREADY_EXIST"));
        }
    }

    public ServerGroup createDtoToServerGroup(ServerGroupCreateDto createDto) {
        return serverGroupMapStruct.serverGroupCreateDtoToServerGroup(createDto);
    }

    public ServerGroup updateDtoToServerGroup(ServerGroupUpdateDto updateDto) {
        return serverGroupMapStruct.serverGroupUpdateDtoToServerGroup(updateDto);
    }

    public ServerGroup data(Headers headers, ServerGroup serverGroup, Integer updateStatus) {
        if (updateStatus == 0) {
            serverGroup.setId(UUIDv7Util.generate());
            serverGroup.setDeletedStatus(0);
            serverGroup.setEnableStatus(serverGroup.getEnableStatus() != null ? serverGroup.getEnableStatus() : 1);
            serverGroup.setCreatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
        } else {
            ServerGroup existing = serverGroupRepository.findByServerGroupId(serverGroup.getId());
            existing.setGroupCode(serverGroup.getGroupCode().trim());
            existing.setGroupName(serverGroup.getGroupName().trim());
            existing.setDescription(serverGroup.getDescription());
            if (serverGroup.getEnableStatus() != null) {
                existing.setEnableStatus(serverGroup.getEnableStatus());
            }
            existing.setUpdatedBy(headers.getOperatedBy() != null ? headers.getOperatedBy().getUserAuthId() : null);
            return existing;
        }
        serverGroup.setGroupCode(serverGroup.getGroupCode().trim());
        serverGroup.setGroupName(serverGroup.getGroupName().trim());
        return serverGroup;
    }
}
