package com.backend.innfrapulseapi.feature.alertRule.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "alert_rules")
public class AlertRule {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "rule_code", nullable = false, unique = true, length = 100)
    private String ruleCode;

    @Column(name = "rule_name", nullable = false, length = 150)
    private String ruleName;

    @Column(name = "metric_name", nullable = false, length = 150)
    private String metricName;

    @Column(name = "operator", nullable = false, length = 20)
    private String operator;

    @Column(name = "threshold", nullable = false, precision = 20, scale = 6)
    private BigDecimal threshold;

    @Column(name = "duration_seconds", nullable = false)
    private Integer durationSeconds = 300;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scope", columnDefinition = "jsonb")
    private Map<String, Object> scope;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "description")
    private String description;

    @Column(name = "deleted_status", nullable = false)
    private Integer deletedStatus = 0;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
