package com.backend.innfrapulseapi.collector.repository;

import com.backend.innfrapulseapi.collector.model.CollectionHistory;
import org.springframework.data.repository.CrudRepository;

public interface CollectionHistoryRepository extends CrudRepository<CollectionHistory, Long> {
}
