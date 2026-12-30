-- ===================================================================
-- V8: Reusable SSH Credentials (Private Key & Password Auth)
-- ===================================================================

CREATE TABLE IF NOT EXISTS ssh_credentials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    credential_code VARCHAR(80) NOT NULL UNIQUE,
    credential_name VARCHAR(150) NOT NULL,
    auth_type VARCHAR(30) NOT NULL,
    private_key_path VARCHAR(255),
    private_key_content_encrypted TEXT,
    passphrase_encrypted TEXT,
    password_encrypted TEXT,
    description TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_status INTEGER NOT NULL DEFAULT 0,
    created_by UUID,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_ssh_credentials_auth_type CHECK (auth_type IN ('PRIVATE_KEY', 'PASSWORD'))
);

CREATE INDEX IF NOT EXISTS idx_ssh_credentials_code ON ssh_credentials(credential_code);
CREATE INDEX IF NOT EXISTS idx_ssh_credentials_enabled ON ssh_credentials(enabled, deleted_status);
