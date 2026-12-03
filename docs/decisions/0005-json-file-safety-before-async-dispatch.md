# ADR-0005: JSON File Safety Before Asynchronous Dispatch

## Status

Accepted on 2026-08-31.

## Context

The previous JSON helper truncated live files directly, used an unmanaged common-pool task for
some saves, keyed locks only by file name, and reported success after write failures. A complete
asynchronous writer also requires immutable snapshots, revisions, queue ownership, coalescing,
shutdown deadlines, and plugin lifecycle integration. Adding an executor inside a file utility
would split that ownership before the platform lifecycle phase exists.

## Decision

Phase 5 implements file correctness first. All JSON calls use one versioned file engine with
per-path locking, candidate validation, synchronized temporary files, atomic replacement where
supported, one validated backup, one corrupt quarantine file, explicit exceptions, and downgrade
protection. Existing raw documents are format 0 and save as format 1 after loading.

Writes complete before the call returns. Phase 6 will add a single lifecycle-owned ordered writer,
immutable snapshot capture, revisions, safe coalescing, and bounded shutdown flushing.

## Consequences

- A failed write cannot truncate the prior live document.
- A corrupt or unsupported document cannot silently become empty state.
- JSON remains a complete backend without MySQL or Redis.
- Save calls may still occupy the calling thread until Phase 6 owns background dispatch.
- One backup and one quarantine file keep recovery understandable; retention expansion requires an
  operational need and a separate reviewed change.
