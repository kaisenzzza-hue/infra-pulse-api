package com.backend.innfrapulseapi.feature.incident.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.incident.model.Incident;
import com.backend.innfrapulseapi.feature.incident.model.IncidentActionDto;
import com.backend.innfrapulseapi.feature.incident.model.IncidentHistory;
import com.backend.innfrapulseapi.feature.incident.repository.IncidentDao;
import com.backend.innfrapulseapi.feature.incident.repository.IncidentHistoryRepository;
import com.backend.innfrapulseapi.feature.incident.repository.IncidentRepository;
import com.backend.innfrapulseapi.feature.incident.util.IncidentUtil;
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
public class IncidentServiceImpl implements IncidentService {

    private final IncidentDao incidentDao;
    private final IncidentRepository incidentRepository;
    private final IncidentHistoryRepository incidentHistoryRepository;
    private final IncidentUtil incidentUtil;
    private final MsgLocaleUtil msgLocaleUtil;

    @Override
    public Map<String, Object> getIncidentList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? incidentDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> items = incidentDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : items.size()), items);
    }

    @Override
    public Map<String, Object> getDetailByIncidentId(Headers headers, UUID id) {
        return incidentDao.getDetailByIncidentId(headers, id, true);
    }

    @Transactional
    @Override
    public Long acknowledge(Headers headers, IncidentActionDto actionDto) {
        Incident incident = loadAndCheckVersion(headers, actionDto);
        String oldStatus = incident.getStatus();
        String actor = incidentUtil.resolveActor(headers);

        incident.setStatus("ACKNOWLEDGED");
        incident.setAcknowledgedAt(OffsetDateTime.now());
        incident.setAcknowledgedBy(actor);
        Incident saved = incidentRepository.save(incident);

        recordHistory(saved.getId(), "ACKNOWLEDGED", oldStatus, "ACKNOWLEDGED", actionDto.note(), actor);
        return saved.getVersion();
    }

    @Transactional
    @Override
    public Long resolve(Headers headers, IncidentActionDto actionDto) {
        Incident incident = loadAndCheckVersion(headers, actionDto);
        String oldStatus = incident.getStatus();
        String actor = incidentUtil.resolveActor(headers);

        incident.setStatus("RESOLVED");
        incident.setResolvedAt(OffsetDateTime.now());
        incident.setResolvedBy(actor);
        if (actionDto.rootCause() != null) incident.setRootCause(actionDto.rootCause());
        if (actionDto.note() != null) incident.setResolutionNote(actionDto.note());
        Incident saved = incidentRepository.save(incident);

        recordHistory(saved.getId(), "RESOLVED", oldStatus, "RESOLVED", actionDto.note(), actor);
        return saved.getVersion();
    }

    @Transactional
    @Override
    public Long assign(Headers headers, IncidentActionDto actionDto) {
        Incident incident = loadAndCheckVersion(headers, actionDto);
        String oldStatus = incident.getStatus();
        String actor = incidentUtil.resolveActor(headers);

        incident.setAssignedTo(actionDto.assignedTo());
        if ("OPEN".equals(oldStatus) || "ACKNOWLEDGED".equals(oldStatus)) {
            incident.setStatus("INVESTIGATING");
        }
        Incident saved = incidentRepository.save(incident);

        recordHistory(saved.getId(), "ASSIGNED", oldStatus, saved.getStatus(), actionDto.note(), actor);
        return saved.getVersion();
    }

    @Transactional
    @Override
    public Long addNote(Headers headers, IncidentActionDto actionDto) {
        Incident incident = loadAndCheckVersion(headers, actionDto);
        String actor = incidentUtil.resolveActor(headers);
        recordHistory(incident.getId(), "NOTE", incident.getStatus(), incident.getStatus(), actionDto.note(), actor);
        return incident.getVersion();
    }

    private Incident loadAndCheckVersion(Headers headers, IncidentActionDto actionDto) {
        Incident incident = incidentRepository.findByIncidentId(actionDto.id());
        if (incident == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
        }
        if (actionDto.version() != null && !actionDto.version().equals(incident.getVersion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Incident was modified concurrently; refresh and retry");
        }
        return incident;
    }

    private void recordHistory(UUID incidentId, String action, String oldStatus, String newStatus, String note, String actor) {
        IncidentHistory history = new IncidentHistory();
        history.setIncidentId(incidentId);
        history.setAction(action);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNote(note);
        history.setActor(actor);
        incidentHistoryRepository.save(history);
    }
}
