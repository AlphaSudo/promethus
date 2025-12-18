-- V1__Create_events_table.sql
-- Event Store schema for Event Sourcing

-- Events table - stores all domain events
CREATE TABLE IF NOT EXISTS events (
    id              BIGSERIAL PRIMARY KEY,
    event_id        UUID NOT NULL UNIQUE,
    aggregate_id    UUID NOT NULL,
    aggregate_type  VARCHAR(100) NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    event_data      JSONB NOT NULL,
    version         INTEGER NOT NULL,
    occurred_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    
    -- Optimistic concurrency: unique constraint on aggregate_id + version
    CONSTRAINT uq_aggregate_version UNIQUE (aggregate_id, aggregate_type, version)
);

-- Indexes for efficient querying
CREATE INDEX idx_events_aggregate_id ON events(aggregate_id);
CREATE INDEX idx_events_aggregate_type ON events(aggregate_type);
CREATE INDEX idx_events_event_type ON events(event_type);
CREATE INDEX idx_events_occurred_at ON events(occurred_at);

-- Snapshots table - for performance optimization
CREATE TABLE IF NOT EXISTS snapshots (
    id              BIGSERIAL PRIMARY KEY,
    aggregate_id    UUID NOT NULL,
    aggregate_type  VARCHAR(100) NOT NULL,
    snapshot_data   JSONB NOT NULL,
    version         BIGINT NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    
    CONSTRAINT uq_snapshot_aggregate UNIQUE (aggregate_id, aggregate_type)
);

CREATE INDEX idx_snapshots_aggregate_id ON snapshots(aggregate_id);

-- Idempotency table - prevent duplicate transactions
CREATE TABLE IF NOT EXISTS idempotency_keys (
    id              BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    response_data   JSONB,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    expires_at      TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_idempotency_expires ON idempotency_keys(expires_at);

-- Account projections (read model)
CREATE TABLE IF NOT EXISTS account_projections (
    account_id      UUID PRIMARY KEY,
    owner_id        VARCHAR(255) NOT NULL,
    balance         DECIMAL(19, 4) NOT NULL,
    currency        VARCHAR(10) NOT NULL,
    status          VARCHAR(20) NOT NULL,
    account_type    VARCHAR(50) NOT NULL,
    version         BIGINT NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_account_projections_owner ON account_projections(owner_id);
CREATE INDEX idx_account_projections_status ON account_projections(status);

COMMENT ON TABLE events IS 'Event store for domain events (Event Sourcing)';
COMMENT ON TABLE snapshots IS 'Aggregate snapshots for performance optimization';
COMMENT ON TABLE idempotency_keys IS 'Idempotency keys for duplicate transaction prevention';
COMMENT ON TABLE account_projections IS 'Read model for account queries (CQRS)';
