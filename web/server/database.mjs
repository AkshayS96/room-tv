import { mkdirSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { openDatabase } from './sqlite.mjs';
import { openNeon } from './neon.mjs';

// One connection per Next server process, including during development hot reloads.
export function getDatabase() {
  if (!globalThis.__roomDatabase || globalThis.__roomDatabaseVersion !== 4) {
    globalThis.__roomDatabase?.close?.();
    if (process.env.DATABASE_URL) globalThis.__roomDatabase = openNeon(process.env.DATABASE_URL);
    else {
      const path = resolve(process.env.SQLITE_PATH || '.room-data/room.sqlite');
      mkdirSync(dirname(path), { recursive: true });
      globalThis.__roomDatabase = openDatabase(path);
    }
    globalThis.__roomDatabaseVersion = 4;
  }
  return globalThis.__roomDatabase;
}
