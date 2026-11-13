CREATE TABLE IF NOT EXISTS tv_presence (
  id TEXT PRIMARY KEY,
  secret_hash TEXT NOT NULL,
  network_hash TEXT NOT NULL,
  addresses TEXT NOT NULL,
  expires_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS tv_presence_network ON tv_presence(network_hash, expires_at);
