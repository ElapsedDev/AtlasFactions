# ADR-0006: Preserve Newer Feature Data During Downgrades

## Status

Accepted on 2026-08-31.

## Context

Server owners may return to an older AtlasFactions build after trying a newer release. Gson ignores
fields that an older Java model does not recognize, but that older model removes those fields the
next time it serializes the record. Increasing the JSON format for every added feature would also
cause older builds to refuse otherwise compatible faction data.

AtlasFactions has no deployed data before this decision, so the first supported persistence
baseline can include a stable preservation container.

## Decision

Format 1 is a long-lived storage format and is not increased for an ordinary additive feature.
Faction records, player records, and global miscellaneous state each contain an opaque
`featureData` JSON object. Missing containers normalize to an empty object.

Feature payloads use stable lowercase namespaced keys:

```text
atlasfactions:<feature>
```

An older build preserves each namespaced value without interpreting, normalizing, or validating
its internal shape. Record copy paths deep-copy the container. New optional feature-owned state
uses this container instead of adding uncoordinated fields to the stable record shape.

Existing core fields are not renamed, removed, or given a different persisted type within format
1. A genuinely incompatible structural change requires a new format, an upgrade migration, and an
explicit downgrade/export plan. Unknown fields outside the documented container are not promised
round-trip preservation.

The compatibility promise starts with builds released from this baseline. Earlier development
builds did not contain the preservation field and cannot be made aware of it retroactively.

## Consequences

- An older compatible build can run without understanding a newer optional feature and retain that
  feature's stored state when it saves.
- Returning to the newer build restores access to the retained feature data.
- Older builds do not execute, display, or validate features they do not contain.
- Format-version refusal remains the safe response for a genuinely incompatible document.
- Gson tree types remain confined to internal JSON persistence records rather than the public core
  API.
- Downgrade round-trip tests are required for every persisted feature container and future format
  changes require both upgrade and downgrade coverage.
