import { neon } from '@neondatabase/serverless';

// Keep SQL private and parameterized. Only the repository's static SQL reaches this adapter.
export function postgresQuery(query) {
  let index = 0;
  return query.replace(/MAX\(applied_revision, \?\)/g, 'GREATEST(applied_revision, ?)').replace(/\?/g, () => `$${++index}`);
}
export function openNeon(url) {
  const sql = neon(url);
  return {
    prepare(query) {
      const text = postgresQuery(query);
      const bound = (values = []) => ({
        bind: (...args) => bound(args),
        first: async () => (await sql.query(text, values))[0] ?? null,
        all: async () => ({ results: await sql.query(text, values) }),
        run: async () => { const result = await sql.query(text, values, { fullResults: true }); return { meta: { changes: result.rowCount } }; },
      });
      return bound();
    },
  };
}
