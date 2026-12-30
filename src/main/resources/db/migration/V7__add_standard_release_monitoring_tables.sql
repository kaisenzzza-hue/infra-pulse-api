-- ===================================================================
-- V7: Standard Release Monitoring Extensions
-- ===================================================================

ALTER TABLE servers DROP CONSTRAINT IF EXISTS ck_servers_status;
ALTER TABLE servers ADD CONSTRAINT ck_servers_status CHECK (
    status IN ('UNKNOWN', 'HEALTHY', 'WARNING', 'CRITICAL', 'UNREACHABLE', 'DEGRADED', 'DISABLED')
);

ALTER TABLE servers
    ADD COLUMN IF NOT EXISTS monitoring_enabled_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS decommissioned_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS owner_team TEXT,
    ADD COLUMN IF NOT EXISTS tags JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN IF NOT EXISTS inventory JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN IF NOT EXISTS check_overrides JSONB NOT NULL DEFAULT '{}'::jsonb;

UPDATE servers
SET monitoring_enabled_at = COALESCE(last_success_at, created_at)
WHERE enabled = TRUE AND monitoring_enabled_at IS NULL;

CREATE TABLE IF NOT EXISTS monitoring_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL,
    revision INTEGER NOT NULL CHECK (revision > 0),
    parent_id UUID REFERENCES monitoring_templates(id),
    checks JSONB NOT NULL,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (code, revision)
);

ALTER TABLE servers
    ADD COLUMN IF NOT EXISTS template_id UUID REFERENCES monitoring_templates(id);

ALTER TABLE server_probes DROP CONSTRAINT IF EXISTS ck_probe_type;
ALTER TABLE server_probes ADD CONSTRAINT ck_probe_type
    CHECK (probe_type IN ('HTTP', 'HTTPS', 'TCP', 'DNS', 'TLS', 'ICMP'));
ALTER TABLE server_probes
    ADD COLUMN IF NOT EXISTS expectations JSONB NOT NULL DEFAULT '{}'::jsonb;

CREATE TABLE IF NOT EXISTS maintenance_windows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id),
    group_id UUID REFERENCES server_groups(id),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    created_by TEXT NOT NULL,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (num_nonnulls(server_id, group_id) = 1),
    CHECK (ends_at > starts_at)
);

CREATE INDEX IF NOT EXISTS ix_maintenance_time ON maintenance_windows(starts_at, ends_at);

ALTER TABLE incidents
    ADD COLUMN IF NOT EXISTS assigned_to TEXT,
    ADD COLUMN IF NOT EXISTS root_cause TEXT,
    ADD COLUMN IF NOT EXISTS resolution_note TEXT,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS notification_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id),
    event_key TEXT NOT NULL UNIQUE,
    channel TEXT NOT NULL,
    state TEXT NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    delivered_at TIMESTAMPTZ,
    last_error_code TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_outbox_due ON notification_outbox(next_attempt_at)
    WHERE state = 'PENDING';
