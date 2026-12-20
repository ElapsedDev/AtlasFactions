# ADR-0008: Direct Versioned Optional-Plugin Adapters

## Status

Accepted on 2026-09-01.

## Context

Optional plugins can expose incompatible APIs across major versions. Keeping those imports in the
shared Bukkit project makes an absent dependency capable of breaking class loading, while a single
reflection-based adapter loses compile-time checking and can hide a wrong method until gameplay
executes it. Protection integrations also cannot use permissive defaults when their decision is
unknown.

WorldGuard is the first security-critical integration to cross this boundary. Its 6.x API uses
WorldEdit vectors and `DefaultFlag`; its 7.x API uses `BlockVector3`, `Flags`, region containers,
and query objects.

Permissions are the second boundary. AtlasFactions must support standalone Bukkit permissions,
LuckPerms 5, and Vault 1 without allowing an optional metadata provider to replace Bukkit's
command-node decision or introduce blocking offline-user loads on the server thread.

Economy is the third boundary. Faction authorization and transfer behavior belong to AtlasFactions,
while Vault service calls and transaction responses must remain isolated from shared Bukkit code.
The historical CoinEngine class never implemented transactions and has no pinned API contract.

Combat tagging is the fourth boundary. AtlasFactions needs one boolean tag-state query for faction
flight, while the detected plugin owns tag creation, expiry, listeners, and NPC behavior.

Placeholders are the fifth boundary. AtlasFactions owns the `factionsuuid` value semantics, while
PlaceholderAPI owns expansion registration and external replacement. The baseline MVdW metadata
did not have an active registration path or matching cleanup contract.

EssentialsX is the sixth boundary. AtlasFactions owns faction teleport and home-protection policy,
while EssentialsX owns delays, cooldowns, vanish state, and its home data. GalacticEssentials no
longer exists as a supported upstream target and will not receive a provider.

Spawner stacks are the seventh boundary. AtlasFactions owns faction values, upgrades, TNT storage,
and missions, while each spawner plugin owns its stored stack count and custom events. Only
AtlasStacker/MobStacker, AdvancedSpawners, and FactionsKore are retained. DIMM/ArkJS, MobExtras,
GalacticStacker, and stale SilkSpawners metadata are retired.

Block history and printer restrictions are the eighth boundary. AtlasFactions owns faction inspect
formatting and raid policy, while CoreProtect owns stored block history and PrinterMode owns its
custom enable event. Joseph GenBuckets, Savage GenBuckets, and SupremeHoes are not retained.

LibsDisguises does not receive a versioned adapter. The project intends to own disguise behavior
later, and retaining the third-party runtime path would keep an unnecessary API and lifecycle
contract. The former faction value is already a dependency-neutral string, so it can be preserved
without keeping the integration active.

## Decision

Core owns small internal integration environment, context, provider, selector, state, status, and
region contracts. Core does not import WorldGuard or WorldEdit.

Each incompatible dependency API generation receives its own integration child project. The first
children are:

```text
:integrations:worldguard-v6
:integrations:worldguard-v7
:integrations:permissions-luckperms-v5
:integrations:permissions-vault
:integrations:economy-vault
:integrations:combat-tag-plus-v1
:integrations:placeholderapi-v2
:integrations:essentialsx-v2
:integrations:coreprotect-v5
:integrations:printermode-v1
:integrations:spawner-atlasstacker-v1
:integrations:spawner-advancedspawners-v3
:integrations:spawner-factionskore-v0
```

Both providers are registered through Java service descriptors and packaged in both AtlasFactions
distributions. Bukkit detects the dependency by its declared plugin name, requires it to be
enabled, parses the leading major version, and selects exactly one supporting provider. Provider
priority ties, unknown majors, construction failures, and missing required dependencies are
explicit failures.

The versioned implementations use direct Java calls against their compile-only APIs. Handwritten
reflection, method-name strings, and per-operation dynamic dispatch are not allowed. Provider
discovery happens once during startup and does not change how runtime WorldGuard queries are
called.

WorldGuard remains optional when no feature requires it. Enabling claim-region checking or
WorldGuard build priority makes it required. Runtime query failures fail closed according to the
meaning of each operation, and the platform lifecycle closes and resets the selected adapter.

Permission providers remain optional. LuckPerms 5 is preferred and Vault 1 is the fallback for
primary-group metadata. The platform always performs permission-node checks through Bukkit. A
missing, unsupported, disabled, or failed metadata adapter leaves Bukkit checks active, and the
LuckPerms adapter reads only already-loaded users rather than blocking for storage I/O.

Economy remains optional and selects an enabled Vault 1 service through the direct economy child.
Missing or failed providers leave a non-null disabled adapter. The Bukkit layer validates amounts,
retains faction withdrawal authorization, orchestrates transfers, and refunds a completed source
withdrawal when the destination deposit fails. No direct CoinEngine provider is advertised without
an implemented and pinned contract.

CombatTagPlus 1 is optional. The direct child compiles against the checksum-locked 1.3.1 JAR and
calls `TagManager.isTagged(UUID)` without reflection. Absence returns untagged to preserve existing
standalone behavior. A runtime failure after successful activation returns tagged because an
unknown protection state must not permit faction flight.

PlaceholderAPI 2 is optional. The direct child compiles against the official 2.11.5 API, registers
the internal `factionsuuid` expansion, delegates requests to a Core-owned resolver supplied by the
Bukkit lifecycle, persists through PlaceholderAPI reloads, and unregisters during Atlas shutdown.
Provider failure preserves original text. MVdWPlaceholderAPI is not declared as supported until a
direct adapter can provide symmetric registration and cleanup.

EssentialsX 2.18 and newer within 2.x is optional at runtime. Both build profiles ship the
adapter. The public build uses the pinned 2.21.2 API. The extended build compiles against the
oldest pinned 2.18.0.0 API and separately checks the same source against 2.21.2.
It uses `IAsyncTeleport` and tracks the EssentialsX warmup target for personal `/back` requests.
Bukkit owns territory checks, enemy-home scheduling, configuration, and cleanup. Missing or failed providers
decline teleport/home operations; active vanish failures hide the player. GalacticEssentials
runtime selection and source coupling are removed.

Approved spawner providers are optional and selected in the established AtlasStacker,
AdvancedSpawners, FactionsKore order. Core owns the stack-count contract and neutral custom-event
handler. Bukkit owns faction gameplay responses. The AtlasStacker adapter owns registration and
cleanup of listeners typed to its external API. Missing and failed providers return the documented
native count of one; invalid external counts are normalized to one.

CoreProtect remains optional. The direct child compiles against CoreProtect 2.12.0/API 5 and
requires the runtime API to report version 5 or newer. It returns neutral block-history records to
Bukkit, which owns inspect messages and command registration. Provider failure returns no history
and does not enable the inspect command.

PrinterMode 1.6+ within 1.x remains optional. Its direct child owns the typed enable listener and
delegates only the cancellation decision to a Core-owned neutral policy implemented by Bukkit.
Unknown policy state cancels printer enable, and adapter shutdown unregisters the listener.

LibsDisguises is retired rather than extracted. Its command, menu, listeners, serializer adapter,
compile coordinate, and plugin metadata are removed. `Faction.disguiseType` and its accessors stay
dormant for downgrade preservation and possible migration into a future Atlas-owned engine. No
runtime code in this checkpoint interprets or applies that value.

## Layout amendment

On 2026-09-01, Core's retained integration types were grouped into their feature packages and the
compatibility-only concrete facades were removed. AtlasFactions does not publish those internal
classes as an API. The amendment does not change provider selection, failure policy, versioned
direct calls, lifecycle cleanup, or the supported integration list. The unused legacy NMS bridge
was also removed because runtime NMS calls already use the selected compatibility adapter.

## Consequences

- Shared Bukkit and Core source can load when WorldGuard, LuckPerms, or Vault is absent.
- WorldGuard 6 and 7 calls retain compile-time checking without reflection.
- Adding an incompatible WorldGuard major requires a new project and provider.
- Adding an incompatible permission-provider major requires a new project and provider.
- Adding an incompatible economy-provider major requires a new project and provider.
- Adding an incompatible combat-provider major requires a new project and provider.
- Adding an incompatible placeholder-provider major requires a new project and provider.
- Adding an incompatible EssentialsX API generation requires a new project and provider.
- Adding an incompatible spawner API generation requires a new project and provider.
- Adding an incompatible CoreProtect or PrinterMode API generation requires a new project and
  provider.
- LibsDisguises cannot return through shared Bukkit code or distribution metadata; a future
  disguise engine must use project-owned contracts and the established version/NMS boundaries.
- Both release JARs grow by only the AtlasFactions adapter bytecode; dependency APIs are not shaded.
- Server certification must cover dependency absence plus each supported major-version combination.
- Other optional integrations can reuse the selection and status foundation as they are extracted.
