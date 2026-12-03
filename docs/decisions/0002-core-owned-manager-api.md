# ADR-0002: Core-Owned Manager API

## Status

Accepted on 2026-08-31.

## Context

The existing project and its consumers use manager entry points such as
`Factions.getInstance()` and `FPlayers.getInstance()`. Replacing these calls with a new public
service layer would create migration work without providing a corresponding user-facing benefit.

## Decision

Keep the supported public API inside core and preserve the manager access pattern. Refactor
construction, repositories, platform behavior, and version adapters behind those managers.
A public `FactionService` replacement is not planned.

## Consequences

- Existing integrations retain familiar calls.
- Manager lifecycle and thread behavior must be documented carefully.
- Core may reference stable, compile-only Bukkit abstractions used by the established API.
- Concrete memory, storage, NMS, and integration implementations remain unsupported internals.
- Convenience methods delegate to one canonical lookup implementation.
