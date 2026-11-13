import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

export function openDatabase(filename = ':memory:') {
  const schema = readFileSync(resolve(process.cwd(), 'migrations/0001_initial.sql'), 'utf8');
  const privacySchema = readFileSync(resolve(process.cwd(), 'migrations/0002_privacy.sql'), 'utf8');
  const sqlite = new DatabaseSync(filename);
  sqlite.exec('PRAGMA journal_mode=WAL; PRAGMA foreign_keys=ON;');
  sqlite.exec(schema);
  sqlite.exec(privacySchema);
  sqlite.exec(readFileSync(resolve(process.cwd(), 'migrations/0004_local_discovery.sql'), 'utf8'));
  return {
    prepare(query) {
      const statement = sqlite.prepare(query);
      const bound = (args = []) => ({
        bind: (...values) => bound(values),
        first: async () => statement.get(...args) ?? null,
        all: async () => ({ results: statement.all(...args) }),
        run: async () => { const result = statement.run(...args); return { meta: { changes: Number(result.changes) } }; },
      });
      return bound();
    },
    close: () => sqlite.close(),
    cleanup: () => {
      const now = Date.now();
      sqlite.prepare('DELETE FROM rate_limits WHERE expires_at < ?').run(now);
      sqlite.prepare('DELETE FROM devices WHERE owner_hash IS NULL AND created_at < ?').run(now - 86400000);
      sqlite.prepare('DELETE FROM sessions WHERE expires_at < ? AND token_hash NOT IN (SELECT owner_hash FROM devices WHERE owner_hash IS NOT NULL)').run(now);
    },
  };
}
