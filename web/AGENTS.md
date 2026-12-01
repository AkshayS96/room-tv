<!-- BEGIN:nextjs-agent-rules -->

## This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->

## Room public website and local editor

Read the root `../AGENTS.md` for product, privacy, native-build and recovery
requirements. Keep public website routes separate from the TV-hosted editor.
Public titles/descriptions and the sitemap share `server/public-pages.mjs`.
Use `src/public-site.ts` for metadata and server-only public configuration, and
`src/public-shell.tsx` for guide navigation. Add a self-canonical for every new
public page. Never inherit the homepage canonical for unrelated content.

The install wizard stores only a step number in tab session storage, not emails
or external account state. Its next buttons are user confirmations, not checks
of Google membership, Play opt-in or a physical TV. The setup thank-you is
noindexed and measures only voluntary self-report pageviews.

Keep analytics on the explicit path allowlist with queries/fragments removed.
Never import public analytics into the offline editor or add event properties
containing TV identifiers, addresses or settings. Update privacy copy if the
public measurement boundary changes.

Support and source links are optional environment configuration. Keep them hidden
when empty; do not invent donation handles or imply a private repository is public.

Preserve existing branding. Verify install resume, external-link guidance, mobile
widths and keyboard focus after changing the wizard. Build the website before
running the TypeScript check because Next.js generates route types.

Public copy uses no dash punctuation; preserve URLs, code, and technical
identifiers. Keep GitHub and Support Room beside each other at the top right
on public pages, including mobile widths. The public repository now defaults
to the reviewed URL in `web/site.json`; an explicitly empty environment override
can hide it.
