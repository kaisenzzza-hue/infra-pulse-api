package com.backend.innfrapulseapi.feature.serverProbe.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.serverProbe.model.ServerProbe;
import com.backend.innfrapulseapi.feature.serverProbe.repository.ServerProbeDao;
import com.backend.innfrapulseapi.feature.serverProbe.repository.ServerProbeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServerProbeServiceImpl implements ServerProbeService {

    private final ServerProbeDao serverProbeDao;
    private final ServerProbeRepository serverProbeRepository;

    @Override
    public Map<String, Object> getProbeList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? serverProbeDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = serverProbeDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByProbeId(Headers headers, UUID id) {
        return serverProbeDao.getDetailByProbeId(headers, id, true);
    }

    @Transactional
    @Override
    public UUID save(Headers headers, ServerProbe probe) {
        return serverProbeRepository.save(probe).getId();
    }
}
