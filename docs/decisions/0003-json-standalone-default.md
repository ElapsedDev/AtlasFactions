# ADR-0003: JSON as the Standalone Default

## Status

Accepted on 2026-08-31.

## Context

Many AtlasFactions servers do not operate a database service. Requiring MySQL would add unnecessary
operations and migration work. At the same time, server networks need an authoritative shared
store and low-latency synchronization.

## Decision

JSON remains the default, complete single-server backend. MySQL is optional and authoritative when
explicitly selected. Redis is optional synchronization infrastructure and does not replace the
authoritative backend.

## Consequences

- Every core feature must work with JSON alone.
- JSON requires atomic writes, backups, schema migrations, and ordered saves.
- Shared multi-server writes are not supported with JSON.
- A failed selected MySQL backend stops startup instead of falling back silently.
- Reliable Redis publication uses an outbox and reconciliation with authoritative data.
