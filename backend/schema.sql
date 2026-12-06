CREATE TABLE IF NOT EXISTS game_accounts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username text NOT NULL,
    password_hash text NOT NULL,
    progress jsonb
);

CREATE UNIQUE INDEX IF NOT EXISTS game_accounts_username_unique ON game_accounts (lower(username));

-- Existing installs may still have email data. Make it optional for new accounts.
DO $migration$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'game_accounts' AND column_name = 'email'
    ) THEN
        ALTER TABLE game_accounts ALTER COLUMN email DROP NOT NULL;
    END IF;
END;
$migration$;

CREATE TABLE IF NOT EXISTS game_sessions (
    token_hash text PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES game_accounts(id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);

CREATE TABLE IF NOT EXISTS game_best_times (
    account_id bigint NOT NULL REFERENCES game_accounts(id) ON DELETE CASCADE,
    mode text NOT NULL CHECK (mode IN ('solo', 'coop')),
    millis bigint NOT NULL CHECK (millis > 0),
    PRIMARY KEY (account_id, mode)
);

CREATE INDEX IF NOT EXISTS game_best_times_rank ON game_best_times (mode, millis, account_id);

ALTER TABLE game_accounts ADD COLUMN IF NOT EXISTS coin_balance integer NOT NULL DEFAULT 0;
ALTER TABLE game_accounts ADD COLUMN IF NOT EXISTS unlocked_skins text[] NOT NULL DEFAULT '{}';

CREATE TABLE IF NOT EXISTS game_coin_pickups (
    account_id bigint NOT NULL REFERENCES game_accounts(id) ON DELETE CASCADE,
    run_id uuid NOT NULL,
    coin_id integer NOT NULL CHECK (coin_id BETWEEN 0 AND 29),
    PRIMARY KEY (account_id, run_id, coin_id)
);
