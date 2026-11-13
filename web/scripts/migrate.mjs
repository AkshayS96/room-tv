import { readFileSync } from 'node:fs';
import { neon } from '@neondatabase/serverless';
import { getDatabase } from '../server/database.mjs';
import nextEnv from '@next/env';

nextEnv.loadEnvConfig(process.cwd());

if (!process.env.DATABASE_URL) { getDatabase(); console.log('Local SQLite database is ready.'); }
else {
  const sql = neon(process.env.DATABASE_URL);
  const statements = ['0001_postgres.sql', '0002_privacy.sql', '0003_discovery.sql', '0004_local_discovery.sql'].flatMap(file => readFileSync(new URL(`../migrations/${file}`, import.meta.url), 'utf8').split(';').map(s => s.trim()).filter(Boolean));
  await sql.transaction(statements.map(statement => sql.query(statement)));
  console.log('Neon schema is ready.');
}
