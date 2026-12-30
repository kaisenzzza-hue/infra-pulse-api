package com.backend.innfrapulseapi.collector.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "collection_history")
public class CollectionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "server_id", nullable = false)
    private UUID serverId;

    @Column(name = "collection_started_at", nullable = false)
    private OffsetDateTime collectionStartedAt;

    @Column(name = "collected_at", nullable = false)
    private OffsetDateTime collectedAt;

    @Column(name = "success", nullable = false)
    private Boolean success;

    @Column(name = "partial_success", nullable = false)
    private Boolean partialSuccess = false;

    @Column(name = "duration_ms")
    private Integer durationMs;

    @Column(name = "error_code", length = 80)
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "failed_metric_families", columnDefinition = "jsonb")
    private Map<String, Object> failedMetricFamilies;
}
