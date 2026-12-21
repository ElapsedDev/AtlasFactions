# Storage and Synchronization

## Duties and attendance

The optional `atlasfactions:duties` entry in `factions.json` under `featureData` holds the last assignment ID, named groups and individual records. Existing factions need no migration. Times are epoch milliseconds. Weekly totals and missed status are calculated from those records. The saved sequence prevents ID reuse after cancellations or pruning.

The faction save captures a wall check, buffer check or mission contribution together with its duty progress and rewards. All use the action's acceptance time. A manual approval dated before submission is rejected before it can invalidate the saved record.

After the first inactivity notice, `nextInactivity` stores the earliest time for another notice in the same duty record. This optional field can be present even when the faction has no assignments. Older saves without it are eligible for a notice on the next scan. Unsent notices and per-player delivery callbacks are never persisted.

Leaving or becoming an alt removes the member from groups and clears unfinished work. Completed and missed records remain until pruned. Startup reconciles group membership and unfinished work with the loaded roster. A damaged duty record fails validation so normal storage recovery can run. See [retention and limits](features/duties.md#server-settings).

## Recruitment data

The optional `atlasfactions:recruitment` entry in `featureData` stores a player's draft and bounded application history in `players.json` and a faction's listing in `factions.json`. Applications use the faction ID and founding time. Imported IDs may contain colons, so only the final colon separates the timestamp. On load, AtlasFactions rebuilds the inbox index and withdraws open applications for missing or replaced factions. The player keeps their history. Protect saves and backups as private data because they can include answers and recruiter notes.

Before accepting an application, the server validates the new record using the same rules as the JSON save. An imported faction with a negative founding time, an empty tag or a tag longer than 256 characters cannot receive a new application until its metadata is corrected. A rejected application leaves existing history and the player's available slots unchanged.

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

Each faction's base selection is stored separately in `factions.json` under `baseRegion.claims`.
Each entry holds the world name and chunk coordinates `x` and `z`. Both unversioned and format 1
files can omit `baseRegion` or set it to `null`. Neither case implies that every claimed chunk
belongs to the base. If the selection was lost, [select the base again](features/base-regions-and-shields.md).

After loading both files, the server checks each selected chunk against `board.json` by world
and coordinates. It removes selections the faction no longer owns and saves the corrected
factions. An empty `claims` list is still valid and counts as a missing base for reminders.

## JSON backend

JSON is the default and first-class single-server backend. It must support all faction features
without MySQL or Redis. The bundled configuration selects it explicitly with
`storage.backend: json`.

Player saves retain the existing `enteringPassword` and `enteringPasswordWarp` fields in `players.json`. The active prompt belongs to the current connection. Loading player data clears the prompt so a restart cannot consume the player's first chat message as a warp password. Saving during a prompt leaves the live attempt active.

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

`conf.json`, `value.json`, and `misc.json` contain fields held in static runtime state. Save and
backup validation check the individual field values on a detached JSON tree. Only an explicit
load applies the selected document to the running server, after validation and any recovery.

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

Faction audit records keep their existing `action` and `payload` fields. `ROLE` retains the
actor, target and role. `ROTATION` retains the roster reason and group. A record with the
wrong action for its history still fails validation.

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

An older build preserves feature keys it does not recognize. A build that recognizes a key can
rewrite its contents on save. For example, a build that supports only levels and quests can drop
achievement history and perk selections when it rewrites progression. Back up the full data
directory before upgrading. If you roll back, restore a matching backup with the server stopped.

Member activity and contribution totals live in each faction's
`featureData["atlasfactions:member-stats"]`, keyed by player UUID. The optional entry holds
the active season ID, calendar boundaries and the three sets of counters. Playtime is stored
in milliseconds. Saving includes elapsed online time up to the snapshot. Live session start
times stay in memory so a restart cannot credit server downtime. Existing format 1 files
without this entry load with no recorded totals.

Competitive records use optional `featureData` keys. `atlasfactions:raid-reports` stores the defender's active report and each side's completed history. `atlasfactions:top-history` stores bounded samples, peak and accumulated lead time. Only new observations populate them. Existing raid log amounts keep their original meaning. Changing progression seasons does not reset competition history.

Atlas captures both sides of each raid together before serializing regions and writing JSON. Older files can omit the competition keys. When a raid report is present, its counters, timestamps and participant records must be complete. An empty participant map and zero hits are valid. Missing fields trigger recovery from the backup of `factions.json`. If neither copy is valid, loading stops and the damaged file stays available for inspection.

The optional `featureData["atlasfactions:progression"]` entry stores the current season, XP,
highest rewarded level, member credit, source limits, repeat-victim cooldowns and quest
windows. Saves capture progression and the faction point balance together. Factions without
the entry start at level zero. Disabling progression preserves recorded totals.

Two optional fields extend that same entry in `factions.json`. Existing saves need no conversion.

| Field | What survives a restart |
| --- | --- |
| `achievements` | Progress by achievement ID, fixed source, target, permanence, XP and points, member credit and completion time. A Faction Top record keeps its best run. A new run needs fresh scans. |
| `perks` | Selected IDs in activation order and the next allowed change time in Unix milliseconds. The current settings determine which bonuses apply. |

The server validates these fields when present. Missing completion times or change timers in
saved entries trigger the usual backup recovery. See [season changes](features/faction-progression.md#objectives-and-resets)
before resetting progress.

Quest windows store the target and rewards from the first contribution and retain actual payouts
until reset. Earlier windows without these fields keep their progress and completion state. An
unfinished older quest requires at least one more unit, even if its target has been lowered. A
missing or invalid completion flag triggers normal JSON backup recovery.

The optional `featureData["atlasfactions:defense-checks"]` entry keeps independent wall and
buffer clocks, pause times, last confirmations, notification flags and a bounded history of
member UUIDs, check types and timestamps. Check counts share the member statistics buckets.
Saving captures the history and its corresponding credit together. No player locations are stored.

The optional `featureData["atlasfactions:alerts"]` array holds recent faction alerts, newest
first. Entries include the kind, timestamp, typed or preset message and, for player actions,
the sender's UUID and name. Panic coordinates, rally points, pings, compass targets and
notification cooldowns stay in memory. Personal preferences use the existing player settings
map. Older records start with notifications enabled and compass tracking off.

Missing `featureData` receives an empty object. Record copy paths deep-copy it. The container is an
internal persistence detail and does not expose Gson through the public core API. Unknown fields
placed elsewhere are not guaranteed to survive an older build's save.

Core persisted field names and types remain stable within format 1. A breaking structural change
requires a new format version, an upgrade migration, a downgrade/export path, and bidirectional
compatibility tests. Plugin releases do not increase the storage format automatically.

### Board downgrades and recovery

`board.json` keeps its existing world and coordinate layout. Temporary claim expiry lives in
`board-raid-claims.json`. The reconstructed location's `FLocation.timestamp` cannot restore it.

**Before downgrading**, stop the server and back up both files together. Allow temporary claims
to expire first if possible. Older builds that ignore raid metadata can read the board but do
not enforce those expiry times. On return, Atlas accepts the metadata when each temporary
chunk still belongs to the recorded faction. Unrelated changes to permanent land are allowed.

If an older build released or transferred a temporary chunk, startup stops at the conflicting
world and coordinates. Preserve the files for inspection. Restore a matching pair from the
same backup with the server stopped. Deleting the metadata can make temporary land permanent.

The ordered writer queues the two board files as one revision. It stages and syncs both
`.tmp` files, then writes a temporary `board.json.pending` marker containing a SHA-256 checksum
of the pair. It replaces both live files before removing the marker. On the next board load or
save, a remaining marker triggers validation of both documents and their combined checksum.
Recovery finishes any outstanding replacements only if the pair matches. If verification fails,
preserve the live files, backups, temporary files, and marker together for inspection. Restore
a known matching board and raid metadata pair before resuming. Without a marker, a legacy board
with no raid metadata still loads normally.

If the first legacy save fails before publishing the marker, the next save can reuse the
completed backups only when they contain the exact live board and the empty metadata generated
for that board. A different board or nonempty metadata requires recovery.

Backups rotate together using `board.json.bak.pending` and the same replacement procedure.
When a live document is damaged, Atlas validates and restores **both** backups together.
If a required backup is missing or unreadable, or raid ownership disagrees with the board,
startup stops. Keep all related files and restore both
documents from the same server backup while the server is stopped. Never delete a pending
marker to force a startup. A missing expiry record could turn a temporary claim into permanent land.

### Recovery and backups

- Maintain one previous valid document at `<name>.json.bak`.
- Abort a save if writing the backup fails. Keep the valid live file in place.
- Validate a candidate backup before restoring it.
- Retain the last corrupt live input at `<name>.json.corrupt`.
- If only the quarantine file remains, stop loading and saving until the data has been inspected
  and restored or deliberately moved aside.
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
