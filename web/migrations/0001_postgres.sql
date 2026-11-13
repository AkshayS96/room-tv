CREATE TABLE IF NOT EXISTS sessions (
  token_hash TEXT PRIMARY KEY,
  created_at DOUBLE PRECISION NOT NULL,
  expires_at DOUBLE PRECISION NOT NULL
);
CREATE TABLE IF NOT EXISTS devices (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  owner_hash TEXT,
  token_hash TEXT NOT NULL UNIQUE,
  pairing_hash TEXT UNIQUE,
  pairing_expires DOUBLE PRECISION,
  config TEXT NOT NULL,
  revision INTEGER NOT NULL DEFAULT 1,
  applied_revision INTEGER NOT NULL DEFAULT 0,
  apps TEXT NOT NULL DEFAULT '[]',
  last_seen DOUBLE PRECISION,
  created_at DOUBLE PRECISION NOT NULL
);
CREATE INDEX IF NOT EXISTS devices_owner ON devices(owner_hash);
CREATE TABLE IF NOT EXISTS rate_limits (
  key TEXT PRIMARY KEY,
  count INTEGER NOT NULL,
  expires_at DOUBLE PRECISION NOT NULL
);
