-- V3__Multi_account_and_beneficiaries.sql
-- Multi-account preferences (nickname, color, primary) and beneficiaries

-- Account preferences (read-model style; one row per account)
CREATE TABLE IF NOT EXISTS account_preferences (
    account_id     UUID PRIMARY KEY,
    owner_id       VARCHAR(255) NOT NULL,
    nickname       VARCHAR(100),
    color_hex      VARCHAR(7),
    is_primary     BOOLEAN NOT NULL DEFAULT false,
    daily_limit    DECIMAL(19, 4),
    monthly_limit  DECIMAL(19, 4),
    created_at     TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at     TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_account_preferences_owner ON account_preferences(owner_id);

COMMENT ON TABLE account_preferences IS 'Display preferences and limits per account (nickname, color, primary flag)';

-- Beneficiaries (saved recipients per owner)
CREATE TABLE IF NOT EXISTS beneficiaries (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id          VARCHAR(255) NOT NULL,
    name              VARCHAR(255) NOT NULL,
    account_number    VARCHAR(50),
    target_account_id UUID NOT NULL,
    beneficiary_group VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    verified          BOOLEAN NOT NULL DEFAULT false,
    color             VARCHAR(7),
    image_url         VARCHAR(500),
    created_at        TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at        TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_beneficiaries_owner ON beneficiaries(owner_id);
CREATE INDEX idx_beneficiaries_target_account ON beneficiaries(target_account_id);

COMMENT ON TABLE beneficiaries IS 'Saved transfer recipients (contact book) per user';

-- Backfill account_preferences for existing accounts (one row per account; first per owner is primary)
INSERT INTO account_preferences (account_id, owner_id, is_primary)
SELECT aggregate_id, owner_id, (rn = 1)
FROM (
    SELECT aggregate_id,
           event_data->>'ownerId' AS owner_id,
           ROW_NUMBER() OVER (PARTITION BY event_data->>'ownerId' ORDER BY occurred_at ASC) AS rn
    FROM events
    WHERE aggregate_type = 'Account' AND event_type = 'AccountCreatedEvent'
) sub
ON CONFLICT (account_id) DO NOTHING;
