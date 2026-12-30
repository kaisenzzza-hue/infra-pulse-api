package com.backend.innfrapulseapi.feature.alertWebhook.repository;

import com.backend.innfrapulseapi.feature.alertWebhook.model.NotificationOutbox;
import org.springframework.data.repository.CrudRepository;

public interface NotificationOutboxRepository extends CrudRepository<NotificationOutbox, Long> {

    boolean existsByEventKey(String eventKey);
}
