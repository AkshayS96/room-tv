CREATE TABLE IF NOT EXISTS device_privacy (
  device_id TEXT PRIMARY KEY REFERENCES devices(id) ON DELETE CASCADE,
  report TEXT NOT NULL,
  reported_at BIGINT NOT NULL
);
