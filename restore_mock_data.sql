-- Mock Data for User 1c0bf376-a87f-42c0-9307-6b27f7b3420e
-- Account ID is same as Owner ID for simplicity in this manual restoration
-- 1. Clear existing data for this ID to avoid conflicts
DELETE FROM account_projections WHERE account_id = '1c0bf376-a87f-42c0-9307-6b27f7b3420e';
DELETE FROM events WHERE aggregate_id = '1c0bf376-a87f-42c0-9307-6b27f7b3420e';

-- 2. Insert Events
-- Event 1: AccountCreated (Version 1)
INSERT INTO events (event_id, aggregate_id, aggregate_type, event_type, event_data, version, occurred_at)
VALUES (
    gen_random_uuid(),
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    'Account',
    'AccountCreatedEvent',
    ('{"eventId": "' || gen_random_uuid() || '", "occurredAt": "' || to_char(NOW() - INTERVAL '4 days', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') || '", "version": 1, "aggregateId": "1c0bf376-a87f-42c0-9307-6b27f7b3420e", "ownerId": "1c0bf376-a87f-42c0-9307-6b27f7b3420e", "currency": "USD", "accountType": "CHECKING"}')::jsonb,
    1,
    NOW() - INTERVAL '4 days'
);

-- Event 2: MoneyDeposited 1000.00 (Version 2)
INSERT INTO events (event_id, aggregate_id, aggregate_type, event_type, event_data, version, occurred_at)
VALUES (
    gen_random_uuid(),
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    'Account',
    'MoneyDepositedEvent',
    ('{"eventId": "' || gen_random_uuid() || '", "occurredAt": "' || to_char(NOW() - INTERVAL '3 days', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') || '", "version": 2, "aggregateId": "1c0bf376-a87f-42c0-9307-6b27f7b3420e", "amount": 1000.00, "currencyCode": "USD", "transactionId": "tx-init-1000", "description": "Initial Deposit"}')::jsonb,
    2,
    NOW() - INTERVAL '3 days'
);

-- Event 3: MoneyWithdrawn 50.00 (Version 3)
INSERT INTO events (event_id, aggregate_id, aggregate_type, event_type, event_data, version, occurred_at)
VALUES (
    gen_random_uuid(),
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    'Account',
    'MoneyWithdrawnEvent',
    ('{"eventId": "' || gen_random_uuid() || '", "occurredAt": "' || to_char(NOW() - INTERVAL '2 days', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') || '", "version": 3, "aggregateId": "1c0bf376-a87f-42c0-9307-6b27f7b3420e", "amount": 50.00, "currencyCode": "USD", "transactionId": "tx-atm-001", "description": "ATM Withdrawal"}')::jsonb,
    3,
    NOW() - INTERVAL '2 days'
);

-- Event 4: MoneyDeposited 200.00 (Version 4)
INSERT INTO events (event_id, aggregate_id, aggregate_type, event_type, event_data, version, occurred_at)
VALUES (
    gen_random_uuid(),
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    'Account',
    'MoneyDepositedEvent',
    ('{"eventId": "' || gen_random_uuid() || '", "occurredAt": "' || to_char(NOW() - INTERVAL '1 day', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') || '", "version": 4, "aggregateId": "1c0bf376-a87f-42c0-9307-6b27f7b3420e", "amount": 200.00, "currencyCode": "USD", "transactionId": "tx-transfer-002", "description": "Transfer from Savings"}')::jsonb,
    4,
    NOW() - INTERVAL '1 day'
);

-- 3. Insert Projection (Final Balance: 1000 - 50 + 200 = 1150)
INSERT INTO account_projections (account_id, owner_id, balance, currency, status, account_type, version, created_at, updated_at)
VALUES (
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    '1c0bf376-a87f-42c0-9307-6b27f7b3420e',
    1150.00,
    'USD',
    'ACTIVE',
    'CHECKING',
    4,
    NOW() - INTERVAL '4 days',
    NOW()
);
