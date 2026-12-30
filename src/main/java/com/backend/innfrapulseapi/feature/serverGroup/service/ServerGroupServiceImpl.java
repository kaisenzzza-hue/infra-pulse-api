package com.backend.innfrapulseapi.feature.serverGroup.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.serverGroup.model.ServerGroup;
import com.backend.innfrapulseapi.feature.serverGroup.repository.ServerGroupDao;
import com.backend.innfrapulseapi.feature.serverGroup.repository.ServerGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServerGroupServiceImpl implements ServerGroupService {

    private final ServerGroupDao serverGroupDao;
    private final ServerGroupRepository serverGroupRepository;

    @Override
    public Map<String, Object> getServerGroupList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? serverGroupDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = serverGroupDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByServerGroupId(Headers headers, UUID id) {
        return serverGroupDao.getDetailByServerGroupId(headers, id, true);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, ServerGroup serverGroup) {
        ServerGroup saved = serverGroupRepository.save(serverGroup);
        return saved.getId();
    }
}
