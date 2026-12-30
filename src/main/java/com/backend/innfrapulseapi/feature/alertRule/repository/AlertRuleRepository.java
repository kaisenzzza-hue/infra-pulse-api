package com.backend.innfrapulseapi.feature.alertRule.repository;

import com.backend.innfrapulseapi.feature.alertRule.model.AlertRule;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface AlertRuleRepository extends CrudRepository<AlertRule, UUID> {

    @Query(value = "select * from alert_rules where id = :id and deleted_status = 0", nativeQuery = true)
    AlertRule findByAlertRuleId(UUID id);

    @Query(value = "select * from alert_rules where rule_code = :ruleCode and deleted_status = 0", nativeQuery = true)
    AlertRule findByRuleCode(String ruleCode);

    @Query(value = "select * from alert_rules where rule_code = :ruleCode and id != :excludeId and deleted_status = 0", nativeQuery = true)
    AlertRule findByRuleCode(String ruleCode, UUID excludeId);
}
