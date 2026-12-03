# Storage and Synchronization

## Goals

- JSON works as a complete standalone backend with no external service.
- MySQL can become the authoritative store for a multi-server network.
- Redis can distribute committed changes without becoming the only durable copy.
- Existing server data remains readable through explicit, tested migrations.
- Storage failures never silently create an empty or divergent dataset.

## Contracts

Core owns repository contracts for the data it needs. Implementations own serialization,
connections, queries, retries, and migrations. Gameplay must not depend on JSON records, SQL rows,
Redis messages, or a concrete connection library.

Repository methods should describe domain operations rather than storage technology. A selected
backend supplies all repositories required for startup. A partially implemented backend cannot be
selected.

Core discovers the configured backend through the typed `StorageProvider` startup contract. The
bundled JSON implementation declares that provider through Java's service registry, constructs its
own serializer and ordered writer, and returns only Core-owned runtime/store contracts. This keeps
Core independent from JSON implementation classes without reflective method dispatch.

`Board` is the single runtime owner of both normal land claims and temporary raid-claim metadata.
The maps remain separate: the normal location-to-faction index stays unchanged, while raid metadata
adds the owning faction ID plus explicit creation and expiration times only for raid chunks. Removing
or replacing a normal claim also removes its raid metadata, and faction-wide unclaims clear both.
Callers receive location snapshots rather than either mutable map.

## JSON backend

JSON is the default and first-class single-server backend. It must support all faction features
without MySQL or Redis. The bundled configuration selects it explicitly with
`storage.backend: json`.

### Save process

The file engine and ordered writer are implemented in `:storage:json`. Every active
JSON store, record, and type adapter is owned by that project and uses the same runtime.

1. Serialize the supplied state into a complete versioned document in memory.
2. Deserialize, normalize, and validate that candidate before touching the live file.
3. Validate the current live file and copy it to the single `.bak` file.
4. Write the complete replacement to a `.tmp` file in the same directory.
5. Flush the stream and synchronize the temporary file descriptor.
6. Atomically replace the live file where supported, with a same-filesystem replacement fallback.
7. Throw a storage exception if any required step fails.

The live file is never truncated before a complete replacement is available. A failed save must
not destroy the previous valid state.

The writer preserves the existing `sync` parameter while giving it real behavior. Both modes first
serialize, normalize, and validate a detached byte snapshot on the calling owner thread. A
`sync = false` save queues the disk replacement and returns; a `sync = true` save waits for the
accepted revision or a newer coalesced revision to finish. All file IO is serialized through one
lifecycle-owned writer with a bounded distinct-file queue and named thread.

### Schema and migration

Each logical document uses this envelope:

```json
{
  "formatVersion": 1,
  "data": {}
}
```

The synthetic raw fixture shape that predates the envelope is format 0. A format 0 document loads
through its registered defaults and migration, then becomes format 1 on the next successful save.
Migrations operate on the JSON tree before domain deserialization, which lets a newly added
primitive field receive a deliberate default rather than Java's accidental `0` or `false`.

Future persisted-field changes follow this sequence:

1. Increase that document's current format version.
2. Register the migration from the previous version.
3. Add defaults only when the old JSON field is absent.
4. Normalize nullable collections and references after deserialization.
5. Validate domain invariants.
6. Add a migration and save/reload test.

Once deployed data exists, sanitized fixtures from supported previous releases are retained as
compatibility inputs.

The Board store contract carries both maps, but JSON keeps the established world/coordinate shape
of `board.json` so older AtlasFactions builds can still load normal claims. New raid metadata is
written to `board-raid-claims.json`; an older build ignores that sidecar and can still start, while
returning to the newer build restores the dormant expiration metadata. Raid expiration does not use
`FLocation.timestamp`; that timestamp belongs to the reconstructed location object and is not
durable feature state.

```text
prior-schema fixture
    -> migration 1
        -> migration 2
            -> current model
```

Migration tests verify both the loaded domain values and a save/reload round trip. Unknown future
schemas stop startup; they are not interpreted as empty data.

### Downgrade preservation

Format 1 remains stable across ordinary additive releases. A new optional feature does not increase
the format merely because it needs persisted state. Faction records, player records, and global
miscellaneous state contain an opaque `featureData` object with stable lowercase namespaced keys:

```text
atlasfactions:<feature>
```

Builds released from this baseline preserve every value inside that object even when they do not
understand the owning feature. An older build can therefore load and save the shared faction data
while leaving newer feature state dormant. Returning to the newer build makes that retained state
available again.

Missing `featureData` receives an empty object. Record copy paths deep-copy it. The container is an
internal persistence detail and does not expose Gson through the public core API. Unknown fields
placed elsewhere are not guaranteed to survive an older build's save.

Core persisted field names and types remain stable within format 1. A breaking structural change
requires a new format version, an upgrade migration, a downgrade/export path, and bidirectional
compatibility tests. Plugin releases do not increase the storage format automatically.

### Recovery and backups

- Maintain one previous valid document at `<name>.json.bak`.
- Validate a candidate backup before restoring it.
- Retain the last corrupt live input at `<name>.json.corrupt`.
- Never overwrite corrupt input with an empty default automatically.
- Report the chosen recovery source.
- If both live and backup documents are invalid, stop loading with both failures retained.
- If the live document has a newer format than the running plugin supports, stop without falling
  back to an older backup or overwriting the file.

### Concurrency

The file engine serializes load and save operations with a thread-safe lock keyed by normalized
absolute file path. This prevents two store instances in the same process from replacing one file
at the same time. It does not make JSON a shared-filesystem backend.

The ordered writer assigns monotonically increasing revisions and coalesces only queued complete
file snapshots with the same absolute path. An active write finishes before the newest queued
revision for that file, and callers waiting on a coalesced revision wait for its replacement. The
writer is for complete state documents, not an event or audit-message queue. Shutdown cancels
gameplay producers, performs final saves, closes writer intake, flushes accepted writes within the
configured bound, and reports rejection, failure, or timeout clearly.

JSON is not a shared-filesystem or multi-server backend. Multiple servers must not write the same
JSON data directory.

## MySQL backend

MySQL is optional. When selected, it is authoritative and must provide every required repository.

- Use a bounded connection pool.
- Use transactions for multi-record invariants.
- Apply versioned schema migrations before gameplay starts.
- Use prepared statements and explicit indexes.
- Keep network work off server and region threads.
- Use entity revisions or optimistic locking for conflicting writes.
- Expose connection and migration health without exposing credentials.

If MySQL is selected and unavailable, startup stops safely. AtlasFactions must not fall back to
local JSON automatically because that would create a divergent source of truth.

## Redis synchronization

Redis is optional and intended for low-latency synchronization and cache invalidation. MySQL
remains authoritative for a networked installation.

Important changes use Redis Streams rather than relying exclusively on fire-and-forget Pub/Sub.
Each message envelope contains at least:

```text
event ID
event type
event schema version
entity ID
entity revision
origin server ID
timestamp
correlation ID
attempt count
payload
```

Consumers are idempotent. Applying the same event twice produces the same final state. For
broadcast synchronization, each Minecraft server uses an independent consumer group so every
server observes every relevant change.

### Database outbox

Authoritative state and its outbox entry are committed in one MySQL transaction. A relay publishes
outbox entries to Redis and marks them delivered after confirmation. This prevents a successful
database commit followed by a Redis outage from losing the notification permanently.

Periodic reconciliation compares revisions with the authoritative store and repairs missed or
out-of-order cache state.

### Retry and dead-letter queue

Processing follows a bounded policy:

```text
stream entry
    -> process
        -> success: acknowledge
        -> transient failure: retry with backoff
        -> permanent or exhausted failure: append to DLQ and acknowledge original
```

The dead-letter stream retains the original envelope, failure category, sanitized error, first and
last failure timestamps, and retry count. Administrator tooling will support listing, inspecting,
replaying, and discarding DLQ entries. Replay preserves idempotency identifiers.

The DLQ does not replace logging, reconciliation, or the authoritative database.

## Observability

Storage diagnostics include backend state, queue depth, last successful save or commit, schema
version, retry counts, reconciliation lag, and DLQ size. Metrics must avoid faction-sensitive data
and credentials.
