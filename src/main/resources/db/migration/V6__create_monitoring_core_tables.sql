-- ===================================================================
-- V6: Agentless Server Monitoring Core Tables
-- ===================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS server_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_code VARCHAR(80) NOT NULL UNIQUE,
    group_name VARCHAR(150) NOT NULL,
    description TEXT,
    enable_status INTEGER NOT NULL DEFAULT 1,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS servers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES server_groups(id),
    server_code VARCHAR(80) NOT NULL UNIQUE,
    server_name VARCHAR(150) NOT NULL,
    hostname VARCHAR(255),
    vpn_ip INET NOT NULL,
    ssh_port INTEGER NOT NULL DEFAULT 22,
    environment VARCHAR(40) NOT NULL,
    operating_system VARCHAR(100),
    location VARCHAR(150),
    ssh_username VARCHAR(100) NOT NULL,
    credential_reference VARCHAR(255) NOT NULL,
    collection_interval_seconds INTEGER NOT NULL DEFAULT 60,
    connect_timeout_ms INTEGER NOT NULL DEFAULT 5000,
    command_timeout_ms INTEGER NOT NULL DEFAULT 10000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    last_seen_at TIMESTAMPTZ,
    last_collection_at TIMESTAMPTZ,
    last_success_at TIMESTAMPTZ,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_servers_ssh_port CHECK (ssh_port BETWEEN 1 AND 65535),
    CONSTRAINT ck_servers_collection_interval CHECK (collection_interval_seconds >= 30),
    CONSTRAINT ck_servers_status CHECK (
        status IN ('UNKNOWN', 'HEALTHY', 'WARNING', 'CRITICAL', 'UNREACHABLE', 'DISABLED')
    )
);

CREATE INDEX IF NOT EXISTS idx_servers_group_id ON servers(group_id);
CREATE INDEX IF NOT EXISTS idx_servers_enabled_status ON servers(enabled, status);
CREATE INDEX IF NOT EXISTS idx_servers_vpn_ip ON servers(vpn_ip);

CREATE TABLE IF NOT EXISTS collection_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    collection_started_at TIMESTAMPTZ NOT NULL,
    collected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL,
    partial_success BOOLEAN NOT NULL DEFAULT FALSE,
    duration_ms INTEGER,
    error_code VARCHAR(80),
    error_message TEXT,
    failed_metric_families JSONB,
    CONSTRAINT ck_collection_duration CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

CREATE INDEX IF NOT EXISTS idx_collection_server_time
    ON collection_history(server_id, collected_at DESC);

CREATE INDEX IF NOT EXISTS idx_collection_failures
    ON collection_history(collected_at DESC)
    WHERE success = FALSE;

CREATE TABLE IF NOT EXISTS alert_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rule_code VARCHAR(100) NOT NULL UNIQUE,
    rule_name VARCHAR(150) NOT NULL,
    metric_name VARCHAR(150) NOT NULL,
    operator VARCHAR(20) NOT NULL,
    threshold NUMERIC(20, 6) NOT NULL,
    duration_seconds INTEGER NOT NULL DEFAULT 300,
    severity VARCHAR(20) NOT NULL,
    scope JSONB,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_alert_operator CHECK (
        operator IN ('GT', 'GTE', 'LT', 'LTE', 'EQ', 'NE')
    ),
    CONSTRAINT ck_alert_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_alert_duration CHECK (duration_seconds >= 0)
);

CREATE TABLE IF NOT EXISTS incidents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id) ON DELETE SET NULL,
    alert_rule_id UUID REFERENCES alert_rules(id) ON DELETE SET NULL,
    fingerprint VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at TIMESTAMPTZ,
    acknowledged_by VARCHAR(150),
    resolved_at TIMESTAMPTZ,
    resolved_by VARCHAR(150),
    last_notified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_incident_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_incident_status CHECK (
        status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING', 'RESOLVED')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_active_incident_fingerprint
    ON incidents(fingerprint)
    WHERE status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING');

CREATE INDEX IF NOT EXISTS idx_incidents_status_started
    ON incidents(status, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_incidents_server_started
    ON incidents(server_id, started_at DESC);

CREATE TABLE IF NOT EXISTS incident_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    action VARCHAR(50) NOT NULL,
    old_status VARCHAR(30),
    new_status VARCHAR(30),
    note TEXT,
    actor VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_incident_history_incident_time
    ON incident_history(incident_id, created_at DESC);

CREATE TABLE IF NOT EXISTS server_probes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    probe_code VARCHAR(100) NOT NULL,
    probe_type VARCHAR(20) NOT NULL,
    target VARCHAR(500) NOT NULL,
    interval_seconds INTEGER NOT NULL DEFAULT 60,
    timeout_ms INTEGER NOT NULL DEFAULT 5000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_server_probe UNIQUE(server_id, probe_code),
    CONSTRAINT ck_probe_type CHECK (probe_type IN ('HTTP', 'TCP'))
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor VARCHAR(150) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id VARCHAR(150),
    source_ip INET,
    details JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_time ON audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_resource ON audit_logs(resource_type, resource_id);
