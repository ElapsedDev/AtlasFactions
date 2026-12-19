# Threading and Task Ownership

## Principle

Asynchronous execution is a tool for moving blocking or independent work away from a server tick.
It does not make Bukkit operations safe and does not automatically make code faster.

The current runtime implements this policy with one lifecycle-owned scheduler, bounded worker,
packet, storage, and external-I/O lanes, and one ordered JSON writer. The Bukkit platform supplies
classic main-thread semantics.
The Modern-only Folia platform supplies direct global, region, and entity scheduling and is
selected without loading the Bukkit scheduler.

Every task must have an explicit owner:

| Work | Required owner |
| --- | --- |
| Entity or player state | The server thread or owning entity scheduler |
| Block, chunk, inventory, or world state | The server thread or owning region scheduler |
| Global server state | The server thread or global scheduler |
| File, SQL, Redis, or HTTP I/O | A bounded asynchronous I/O executor |
| Pure calculation over immutable data | A bounded worker executor |
| Applying an asynchronous result | The appropriate server, region, or entity owner |

## Scheduler contract

Gameplay uses a project-owned scheduler abstraction with operations equivalent to:

```text
runGlobal
runAtLocation
runAtLocationDelayed
runAtLocationRepeating
runForEntity
runForEntityDelayed
runForEntityRepeating
runAsyncIO
isOwnedByCurrentThread
```

The baseline Platform module provides Bukkit scheduling. Paper layers capabilities on top without
replacing that scheduler. Folia replaces the baseline through `:platform:folia`, which compiles
directly against the 1.19.4 API. Core gameplay never imports Folia or selects a scheduler itself.

Recurring jobs that scan global in-memory faction state remain on the global owner. Any player,
entity, inventory, block, or chunk portion is then dispatched to its entity or region owner.
Messages check ownership and dispatch only when the caller is on the wrong player thread. Packet
payloads are captured on the owner first and may then use the bounded packet lane.

## Asynchronous workflow

The normal workflow is:

1. Read required Bukkit state on its owning thread or region.
2. Convert it into an immutable project-owned snapshot.
3. Perform blocking I/O or expensive pure calculation asynchronously.
4. Validate that the result is still current using an ID, revision, or generation.
5. Apply mutations on the correct owning thread or region.

Live `Player`, `Entity`, `Chunk`, `Inventory`, and mutable faction objects must not be carried into
arbitrary executor callbacks. A narrow packet-transport callback may retain the recipient or target
handle required by the packet adapter, but it may not read new Bukkit state or perform gameplay
mutation there. Location, color, equipment, recipients, and all other payload values are captured
on the owner thread first. Optional-plugin APIs do not become packet-safe merely because they
eventually send packets; those calls remain owner-thread work unless their documented contract
explicitly permits asynchronous use.

## Executor rules

- Do not use the global `CompletableFuture` common pool.
- Do not create unmanaged executors inside listeners, commands, menus, or repeating tasks.
- Executors are owned by the platform lifecycle and have descriptive thread names.
- Queues are bounded and define their backpressure or rejection behavior.
- Repeating work must not overlap unless overlap is explicitly designed and tested.
- External calls use timeouts and cancellation.
- All plugin-owned executors stop during shutdown.
- The build rejects direct Bukkit scheduler access outside the platform scheduler, common-pool
  futures, gameplay-owned threads/executors/timers, and parallel common-pool streams.

## Shared state

- Prefer single-owner mutation and immutable snapshots.
- Use `ConcurrentHashMap` only when multiple threads genuinely access the same map.
- A concurrent collection does not make the mutable values inside it thread-safe.
- Multi-step state changes require an explicit lock, transaction, actor/owner, or atomic operation.
- Cache entries include revisions when stale asynchronous results could overwrite newer state.

The current core managers use concurrent maps for faction ID, normalized tag, and player UUID
lookups. Menu, flight, tracker, and temporary-home registries used by multiple Folia regions also
use concurrent containers. Their collection methods create snapshots. These choices permit lookup
and snapshot work without exposing the maps, but compound faction/player mutations still require
their explicit owner or lock. The create-once UUID path is covered by a concurrent lookup test.

## Faction alerts and navigation

The sender captures the world name and block coordinates on the player's entity owner.
Each faction synchronizes its own cooldowns, marker changes and history snapshots. Delivery
runs outside that lock on each recipient's entity scheduler. It rechecks the active settings,
membership, permissions and personal preferences before sending. A newer marker supersedes
a queued notice for the previous marker. Concurrent member and alt sets allow a player to
leave during recipient selection. Buffer checks scan a snapshot of the base before querying
land ownership. The region lock is released before any board lookup.

A reminder stays pending until a current recipient accepts it for delivery or the audience
is empty or ineligible. A newer batch or a successful check invalidates old callbacks.
Pending batches stay out of JSON. Only the region that commits a raid opening announces it.

Navigation shares the existing once-per-second position update. Distance, direction, action
bars and compass changes run on the viewer's entity owner, including when the viewer stands
still. The plugin restores a compass only while it still points to the target it applied.
Only schedulers that own all players during disable can enable compass overrides. Folia
keeps action-bar and chat guidance available without changing compass targets.
The JSON writer receives the alert history snapshot without live locations or player objects.

## Progression and warp prompts

Reward calculations record completion and credit faction points under the faction lock.
The save path takes the same lock for the snapshot. After the update, announcements run on
each recipient's entity scheduler and optional achievement commands run on the global scheduler.
Perk changes take the faction registry lock before the faction lock so a raid cannot start
between checking the two raid flags and updating the selection.

Each warp password attempt has its own prompt. The asynchronous chat listener cancels the
reply and claims that prompt before scheduling validation on the player's entity scheduler.
The timeout competes for the same prompt. A late callback cannot clear a newer attempt.
The entity task rechecks the connection and destination even when a travel bonus removes
the entire warmup. Paid menu trips recheck the destination before withdrawing the fee.

## Player-head lookups

Player-head rendering never performs remote work on a server, region, or entity owner. A cache
miss returns a plain head immediately and submits only the player name to the bounded `IO` lane.
The lookup returns an immutable UUID and texture-value pair; it does not construct or mutate a
Bukkit item. Concurrent requests for the same normalized name share one future.

Online texture properties are captured on the player's entity owner during join or startup.
Legacy texture application stays in its direct versioned NMS adapter, while Paper and Folia use
the direct player-profile API. Existing owned menu refreshes create the textured item after the
value reaches the cache. Missing profiles, timeouts, shutdown, and an unavailable platform
capability all retain the plain cosmetic fallback.

## Storage

Disk and network operations run outside the server thread. Snapshot creation and gameplay-state
mutation remain on the appropriate owner. JSON saves serialize and validate detached bytes before
queueing them. The single writer preserves cross-file submission order and keeps only the newest
queued revision for a file, so an older save cannot replace a newer queued snapshot.

The writer queue is bounded by distinct file keys. A synchronous request waits for its own write or
the newer revision that superseded it. Shutdown stops producers, performs final synchronous saves,
and gives the writer a fixed bounded flush. Rejection, write failure, or timeout is reported rather than
silently abandoning data.

## Tick distribution

`TickWorkDistributor` divides a changing set into fixed partitions using lowest-size insertion.
Fly particles use five partitions and tracker packet refreshes use twenty. Their scheduler triggers
every tick, but each player is processed once per complete partition cycle. This spreads packet
construction and dispatch. Each selected player is handed to its entity scheduler before locations,
nearby entities, equipment, or faction flight state are read. Spiral chunk work reschedules each
step at the next chunk location instead of carrying one repeating task across region boundaries.

Fly-particle membership is seeded at task startup, updated by player join and quit events, and
reconciled once per minute as a missed-event failsafe. The per-tick particle trigger reads only its
next partition. It captures the location, color, and same-world recipients on the entity owner
before the bounded packet lane performs transport.

Tracker cache scans run on each viewer's entity owner and publish immutable maps of target UUIDs
to faction relations. Each viewer's faction can override a relation color with its own focus.
Equipment updates run on the viewer's owner thread on Bukkit, Paper and Folia. Platform senders
must keep the six shared armor templates read-only.

After a missed refresh cycle, the target's owner captures the current armor. The viewer's owner
checks for a newer highlight before restoring all four slots. A failed restore stays pending
for the next cleanup pass. Shutdown restores equipment only where the current thread owns both
players, without waiting for another region.
Both tracker tasks remain disabled when no equipment-packet capability is available.

Repeating jobs capture the current memory-backed settings generation before iterating or
dispatching owner callbacks. Reload publishes new settings objects without changing a generation
already held by a running job; the following job receives the newly published generation. Values
that still come from Bukkit configuration are copied before delayed callbacks use them.

## Review requirement

Every new asynchronous path must document:

- Where it begins.
- Which data crosses the boundary.
- Which executor owns it.
- How errors and cancellation are handled.
- Where the result is applied.
- How stale results and shutdown are handled.

## AtlasGateway

When enabled, accepted gameplay actions append detached event fields to a bounded in-memory queue.
One repeating global task captures faction state for approved identities and checks completion of
the previous sync. Only completed futures are joined. The existing bounded IO lane loads the private
key, serializes the batch and sends signed requests one page at a time. A managed deadline executor
disconnects stalled requests independently of the I/O lane. Reload and disable stop the producer,
request disconnection off the game thread and discard the pending result.

An empty signed exchange establishes the gateway clock before the first capture. Events stay in the
bounded queue during discovery and approval until the gateway confirms the linked identities.
Each page keeps the snapshot, grants and events for one faction together and carries the original
capture time. The global task acknowledges only signed, successful pages. After a partial failure it
recaptures the remaining factions before retrying. A stale page triggers a clock refresh.
No network callback performs a Bukkit lookup.

The gateway uses its own bounded HTTP worker pool. Its SQLite transactions never perform network
calls. A separate delivery worker sends one job at a time, preserving order per subscription.
See [AtlasGateway](gateway.md) for limits and recovery.
