# Development Roadmap

## Current status

The modular foundation and C1-C9 cleanup are complete. AtlasFactions builds one shared gameplay
Core into separate Legacy and Modern distributions, uses standalone JSON storage by default, and
isolates NMS, server-fork capabilities, and optional-plugin APIs in dedicated projects.

The community source candidate awaits a fresh release gate and exact-server validation. See [release verification](release.md).

Normal gameplay and feature development may continue. MySQL and Redis are optional future
infrastructure and are not requirements for standalone servers or ordinary feature work.

## Active work

For each feature:

1. Define gameplay behavior and failure rules.
2. Keep shared rules, commands, listeners, and menus in Core.
3. Add only the platform, NMS, storage, or integration capability the feature actually needs.
4. Use `AtlasConfig`, `ItemLibrary`, and in-memory indexes instead of gameplay-time file access.
5. Preserve the established manager API and persisted data unless a migration is deliberate.
6. Add focused Legacy and Modern coverage for behavior that can regress.
7. Run `clean check`; run `clean releaseCheck` for a release artifact.
8. Update the changelog and affected current documentation.

Performance changes require a real hot path or reported problem. New benchmark suites, dirty-save
tracking, snapshot frameworks, and background infrastructure are not standing requirements.

## Next feature proposal

A player looking for a faction could use **/f lff** to publish an opt-in profile with preferred roles, experience, availability and time zone. Recruiters could filter active profiles and use the existing invitation flow. Plan for expiry, withdrawal, contact privacy and moderation before enabling listings. This command is proposed for a future release.

## Live-server certification

Certification is release work, not a blocker for local feature development. Each advertised server
line needs the matching distribution, Java runtime, exact server JAR, accepted Minecraft EULA, and
recorded smoke result. The initial matrix is:

| Line | Distribution | Current state |
| --- | --- | --- |
| Spigot 1.8.8 | Legacy | Direct NMS adapter built; current artifact not live-certified |
| Spigot 1.12.2 | Legacy | Direct NMS adapter built; current artifact not live-certified |
| Spigot 1.16.5 | Legacy | Earlier artifact passed; current artifact not live-certified |
| Spigot/Paper 1.17+ | Modern | Exact live rows pending |
| Folia 1.19.4+ | Modern | Scheduler boundary verified; exact live rows pending |

## Optional Phase 10: MySQL

Add MySQL only when a network needs an authoritative shared backend.

- Implement the same store contracts as JSON.
- Use pooled connections, prepared statements, indexes, and migrations.
- Keep every network operation off server and region threads.
- Provide verified JSON import and rollback guidance.
- Stop startup when explicitly selected MySQL is unavailable; never silently change backends.

## Optional Phase 11: Redis

Add Redis only when committed cross-server synchronization is required.

- Treat MySQL as authoritative and publish committed changes through an outbox.
- Use idempotent consumers, entity revisions, bounded retries, and pending-message recovery.
- Send exhausted messages to a dead-letter stream with inspect and replay commands.
- Reconcile in-memory state with the authoritative backend after outages.
- Never use Redis as the only durable copy of faction data.

## Deliberately excluded

- A private addon-folder classloader. Extensions remain normal Bukkit plugins.
- Reflection-based NMS or optional-plugin dispatch.
- Required MySQL or Redis for standalone operation.
- One configuration manager per YAML file.
- One test or enum constant for every configurable menu item.
