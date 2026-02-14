-- V2__Security_and_snapshots.sql
-- Phase 2: Security & Resilience schema changes

-- ═══════════════════════════════════════════════════════════════════════════
-- AUDIT LOG TABLE — persistent record of all account operations
-- ═══════════════════════════════════════════════════════════════════════════

CREATE TABLE IF NOT EXISTS audit_log (
    id              BIGSERIAL PRIMARY KEY,
    user_id         VARCHAR(255) NOT NULL,
    action          VARCHAR(100) NOT NULL,
    resource_type   VARCHAR(100) NOT NULL,
    resource_id     VARCHAR(255),
    client_ip       VARCHAR(45),
    http_method     VARCHAR(10),
    request_uri     VARCHAR(500),
    http_status     INTEGER,
    details         JSONB,
    occurred_at     TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_audit_log_user_id ON audit_log(user_id);
CREATE INDEX idx_audit_log_action ON audit_log(action);
CREATE INDEX idx_audit_log_occurred_at ON audit_log(occurred_at);
CREATE INDEX idx_audit_log_resource ON audit_log(resource_type, resource_id);

COMMENT ON TABLE audit_log IS 'Security audit trail for all account operations';

-- ═══════════════════════════════════════════════════════════════════════════
-- SNAPSHOT IMPROVEMENTS — add index for faster snapshot lookups by version
-- ═══════════════════════════════════════════════════════════════════════════

CREATE INDEX IF NOT EXISTS idx_snapshots_version ON snapshots(aggregate_id, version DESC);
