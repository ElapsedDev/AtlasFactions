# Architecture

## Status

The modular foundation and C1-C9 cleanup are complete. Dependency-free utilities live in
`:commons`; gameplay, managers, commands, listeners, menus, configuration, and runtime contracts
live in `:core`; and concrete JSON persistence lives in `:storage:json`. Platform, compatibility,
exact NMS, and optional-plugin behavior are isolated in direct child projects. See [release validation](release.md) for the current certification status.

Temporary runtime state is owned by the feature that creates it. Player membership uses UUIDs,
live collections stay private, cross-owner reads use detached snapshots, and quit cleanup removes
menu, flight, tracker, see-chunk, position, visualization, and region-selection state. Faction-top
advancement belongs to the global scheduler; player-visible completion belongs to each entity
scheduler. During disable or startup rollback, player-visible flight and tracker equipment are
restored on their entity owners, scheduled work is cancelled, and only then is temporary state
cleared. The Bukkit scheduler supplies normal single-thread behavior, while the Folia scheduler
applies the same calls to global, region, and entity owners.

## Goals

AtlasFactions will:

- Preserve the familiar `Factions.getInstance()` and `FPlayers.getInstance()` entry points.
- Share faction rules and features between Legacy and Modern distributions.
- Isolate version-specific, fork-specific, and optional-plugin code at the edges.
- Support a complete standalone JSON configuration.
- Allow optional SQL persistence and Redis synchronization for server networks.
- Make unsafe startup, data loss, and protection bypasses visible and actionable.

## Project structure

```text
AtlasFactions
├── commons
├── gateway
├── core
├── platform
│   ├── folia
│   ├── paper-v1_17
│   └── paper-v1_18
├── compatibility
│   ├── legacy
│   └── modern
├── nms
│   ├── nms-v1_8_R3
│   ├── nms-v1_12_R1
│   └── nms-v1_16_R3
├── storage
│   └── json
├── integrations
│   ├── permissions-luckperms-v5
│   ├── permissions-vault
│   ├── economy-vault
│   ├── combat-tag-plus-v1
│   ├── placeholderapi-v2
│   ├── essentialsx-v2
│   ├── coreprotect-v5
│   ├── printermode-v1
│   ├── spawner-atlasstacker-v1
│   ├── spawner-advancedspawners-v3
│   ├── spawner-factionskore-v0
│   ├── worldguard-v6
│   └── worldguard-v7
└── distribution
    ├── legacy
    └── modern
```

[AtlasGateway](gateway.md) runs in its own JVM and depends only on Commons among the project modules.
The plugin sends detached snapshots to one paired gateway. Only the plugin owns the gameplay JSON.
Gateway SQLite stores credentials, subscriptions, replay protection and outbound delivery jobs.

MySQL and Redis remain optional future infrastructure.

### Current foundation

The current build contains these buildable projects:

```text
:commons
:gateway
:core
:platform
:platform:folia
:platform:paper-v1_17
:platform:paper-v1_18
:compatibility:legacy
:compatibility:modern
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
:integrations:worldguard-v6
:integrations:worldguard-v7
:nms:nms-v1_8_R3
:nms:nms-v1_12_R1
:nms:nms-v1_16_R3
:storage:json
:distribution:legacy
:distribution:modern
```

Gradle also contains the `:compatibility`, `:integrations`, `:nms`, `:storage`, and `:distribution`
coordinator nodes. The coordinator nodes contain no source or artifacts; `:platform` is a buildable
baseline module.

Commons owns dependency-free utilities. Core owns the complete normal Bukkit gameplay/plugin and
the stable manager entry points. Storage JSON owns the concrete JSON persistence implementation.
JSON, compatibility, platform, and integration providers depend on Core contracts; versioned fork
children may also depend on the platform baseline. No forwarding API
project or separate API artifact is produced. Each distribution assembles Core, the Bukkit platform
baseline, JSON storage, and the correct edge providers. Modern additionally packages the versioned
Paper and Folia providers, while Legacy packages only its Legacy compatibility provider.

## Responsibilities

### Commons

`commons` owns stateless, independently testable Java utilities and small value types that require
only the JDK. It does not depend on Core, Bukkit, Paper, NMS, storage implementations, integrations,
or external runtime libraries. A class does not qualify merely because its name ends in `Util`.

### Core

`core` owns:

- Stable manager entry points, including `Factions`, `FPlayers`, `Faction`, and `FPlayer`.
- Faction rules, relationships, roles, claims, permissions, missions, and upgrades.
- In-memory indexes and registries, including Board-owned normal and temporary raid claims.
- Plugin startup and shutdown, configuration, commands, listeners, menus, and gameplay tasks.
- Storage, compatibility, platform, and integration contracts required by gameplay.

The established manager methods accept stable Bukkit abstractions such as `Player`. For that reason,
Core compiles against the oldest supported Bukkit API. Core must not import CraftBukkit, direct
NMS, Paper-only APIs, or optional-plugin implementations.

Core keeps the gameplay-facing contracts and calls only the installed `PlatformRuntime`. It does
not construct Bukkit, Paper, Folia, Leaf, or custom-fork implementations.

### Platform

`:platform` owns the always-packaged Bukkit scheduler and synchronous chunk implementation.
On Legacy 1.8, the exact `v1_8_R3` provider adds viewer-only equipment packets. Other Legacy
revisions keep the Bukkit baseline. Matching fork providers apply in ascending priority. On Paper 1.18+, the active runtime
is `bukkit + paper-async-chunks-v1_17 + paper-equipment-v1_18`; each layer replaces only the
capability it owns. Leaf and other declared Paper descendants receive the Paper layers, while an
unknown Bukkit-compatible fork retains only the baseline.

Folia 1.19.4+ selects only `folia-v1_19_4`, which provides its scheduler, region-owned chunk
loading, and equipment packet capability directly against the Folia API. The Bukkit and Paper
providers deliberately reject Folia so global Bukkit semantics cannot leak into that runtime.
Future GemSpigot or other custom-fork support receives a direct child after its real API,
supported range, and tests are available. Fork detection is never based on an
unrelated Minecraft version unless the capability itself was introduced in that version.

### Compatibility

Compatibility has one Core-owned `CompatibilityAdapter` contract. Legacy and Modern each provide
one implementation containing version-sensitive material, item-data, action-bar, height, armor
classification, and particle operations. Chunk loading, equipment sending, and scheduling belong
to Platform. Public Bukkit APIs are preferred. NMS is used only when no
adequate supported API exists.

The adapter exposes a small availability/limitation report for diagnostics, but there is no class
per capability. An unsupported required operation must stop startup instead of becoming a no-op.

### NMS

The `:nms` coordinator owns exact-revision child projects. Each child compiles against its
matching Spigot implementation and contains one adapter for all direct NMS operations used by that
revision.
The initial children are `nms-v1_8_R3`, `nms-v1_12_R1`, and `nms-v1_16_R3`. Legacy compatibility
selects the matching adapter directly. Shared Bukkit gameplay never imports these implementations,
and unknown revisions fail startup.

Per-operation reflection is not an accepted NMS compatibility mechanism. The former reflective
Legacy item-data adapter has been removed. `verifyNmsBoundaries` rejects reflection and foreign
revision imports inside every exact NMS child.

### Configuration

`AtlasConfig` is the single entry point for YAML-backed settings. It publishes small, typed snapshots
for plugin, faction, fly, raid, faction-top, and upgrade settings, so gameplay uses grouped calls such
as `AtlasConfig.getInstance().getFly().isEnabled()`. Ordinary strings, booleans, numbers, and string
lists use `@ConfigValue`; the field initializer is its default, and a missing value is written
automatically. An annotation can select another file without changing the binder or gameplay call.

The annotation scan and adapter selection run only during startup and `/f reload`. Published category
objects are replaced as complete snapshots, and gameplay performs no reflection or YAML lookup.

Nested settings that construct gameplay objects, such as fly particles, raid phases, upgrades, and
configured item values, use feature-specific adapters and become read-only in-memory collections.
The adapter receives the selected YAML file, so moving a category out of `config.yml` does not retain
a hidden dependency on the old file. `Cache` is reserved for temporary runtime state and does not
own YAML-backed settings.

The same class owns `config.yml`, `factions.yml`, and `menus.yml`; no additional configuration
manager or format-version framework is required. `config.yml` owns plugin identity and operational
settings. Legacy gameplay keys remain as an import and downgrade fallback.
`factions.yml` owns general gameplay sections, while complete menu-backed feature sections stay in
`menus.yml` so one feature does not gain two competing sources of truth. Category values are
overlaid onto Bukkit's in-memory configuration after reload for external compatibility. Internal
gameplay uses typed settings. The JSON-backed `Conf` system and persistent game data remain separate.

`ItemLibrary` owns configured item templates. During startup and `AtlasConfig` reload it scans
`menus.yml` once, creates detached definitions, and publishes an immutable catalog in one swap. Runtime
calls use an `ItemIcons` key, clone the cached template, and apply request-specific `Refactor`
placeholders without reading YAML or sharing a mutable `ItemStack` between menus. A supplied base
stack supports definitions such as player icons that configure only their title and lore.

Texture `url` values take priority over `material`, matching the established item configuration
behavior. Otherwise regular items are created through `MaterialResolver.createItem`, including
Legacy `data` values. A failed reload retains the prior definition when one exists; missing or
unusable definitions return a barrier and emit a rate-limited warning instead of stopping gameplay.
The deprecated path and `ConfigurationSection` ItemBuilder constructors delegate to ItemLibrary for
one compatibility cycle and do not own another cache.

### Storage and synchronization

Storage projects implement repositories selected during startup. JSON is a complete standalone
backend. MySQL is an optional authoritative backend for networks. Redis distributes changes and
does not replace the authoritative store.

The current JSON project owns version envelopes, ordered tree migrations, safe replacement,
backup validation, quarantine, downgrade protection, Gson adapters, concrete records, and the
faction, player, board, action-record, and miscellaneous stores. Core selects a storage provider
through its typed startup contract and never constructs the JSON implementation directly.

Raid claims do not use a separate static database singleton. Core's `BoardState` carries normal
claims and raid metadata through one store contract. JSON retains the established `board.json`
claim shape and writes the additional metadata to `board-raid-claims.json`, allowing an older build
to ignore the newer sidecar without losing its ability to load normal claims. Expiration and unclaim
mutation run through the global owner-thread scheduler; only detached JSON snapshots and file
replacement cross to the ordered storage writer.

### Integrations

Each optional plugin integration is isolated behind a core-owned contract. Detection, dependency
version validation, initialization, and shutdown are owned by the integration module.

Within Core, integration contracts, hooks, safe wrappers, and fallbacks are grouped by feature
under `integration.<feature>`. Compatibility-only aliases are not retained. The versioned
`:integrations:*` children remain the sole owners of optional-plugin API imports and direct calls.

The first implemented integration boundary is region protection. Bukkit detects the `WorldGuard`
plugin and validates its enabled state and major version. Service providers select either
`:integrations:worldguard-v6` or `:integrations:worldguard-v7`; the selected adapter then makes
direct typed calls to that API generation. The platform wraps runtime protection queries so a
failure cannot grant a build-priority override or allow a claim through an unknown overlap result.
Provider discovery is a startup operation, not reflective per-query dispatch.

Permissions use the same boundary. Core owns the established permission contract, Bukkit always
owns command-node decisions through `CommandSender.hasPermission`, and the selected LuckPerms 5
or Vault 1 adapter supplies primary-group metadata only. This prevents an unavailable or failing
optional plugin from granting access, denying every command, or leaving `PermissionHook` null.
LuckPerms is preferred when both plugins are installed; Vault is the fallback. Primary-group
failures return no group and are rate-limited without changing the Bukkit permission result.

Economy uses a Core-owned provider and transaction-result boundary. Bukkit retains faction
withdrawal authorization, account resolution, formatting, and transfer orchestration. The direct
`:integrations:economy-vault` child owns Vault calls and is constructed only after an enabled Vault
1 plugin exposes an enabled economy service. Provider absence leaves a non-null disabled adapter;
provider exceptions reject the operation. A failed destination deposit refunds the completed
source withdrawal, and a failed refund is treated as a severe data-integrity incident.

Combat tagging uses the same selection boundary. Core owns the one-method combat-state contract,
Bukkit owns detection, lifecycle, status, and failure policy, and
`:integrations:combat-tag-plus-v1` owns the direct `TagManager.isTagged(UUID)` call. Absence returns
the established untagged result. A runtime error after activation returns tagged so faction flight
cannot be granted from an unknown protection state. The dependency's listeners and tag lifecycle
remain entirely owned by CombatTagPlus.

Placeholders use two Core-owned internal contracts. `PlaceholderResolver` describes Atlas-owned
faction and relational values without importing an external placeholder API, while
`PlaceholderIntegration` describes lifecycle state and external text replacement. Bukkit owns the
`factionsuuid` resolver and optional-plugin detection. `:integrations:placeholderapi-v2` directly
extends PlaceholderAPI's expansion class, delegates value requests to the resolver, and owns
registration, replacement, and unregistration. An immutable typed-service map on
`IntegrationContext` supplies the resolver during construction without creating a dependency from
the integration child back to Bukkit.

Essentials uses a Core-owned integration and immutable home value. The direct
`:integrations:essentialsx-v2` child owns typed asynchronous teleport, user, vanish, and home API
calls. A personal `/back` includes a sender who explicitly names themselves. When the
target is ambiguous, the provider warmup must match the sender and their return point.
EssentialsX carries the same target through warmup. Bukkit omits its identity at landing.
For up to 30 seconds, Atlas matches the player and original destination, including centered
safe blocks with the requested facing, then checks the final destination after redirects.
An ambiguous relocation keeps both arrivals protected. Cancellation retires the matching
warp without consuming the personal return.
Bukkit wraps that adapter with faction policy, command handling, the scheduled
enemy-home check, configuration, safe degraded results, and deterministic listener/task cleanup.
The shared historical `EssentialsX` class delegates to the selected hook and imports no external
API. GalacticEssentials is outside the supported architecture and has no provider.

Spawner integrations use a Core-owned count contract and neutral event handler. Bukkit owns
selection, safe count normalization, faction-top values, upgrades, TNT storage, and missions. The
three direct children own AtlasStacker/MobStacker 1, AdvancedSpawners 1-3, and FactionsKore 0.4+
API types. AtlasStacker's child also owns its custom listeners and unregisters them on lifecycle
close. The native Bukkit adapter always remains available with a count of one.

### Distributions

Distribution projects contain no gameplay rules. They assemble the correct platform,
compatibility, storage, and integration implementations into the server JAR.

## Dependency direction

```text
distribution
    -> core / platform / compatibility / integrations / storage / synchronization
        -> exact NMS children where compatibility requires server internals
        -> core contracts and stable manager entry points
            -> core domain rules
        -> commons where a dependency-free utility is needed
```

Dependencies must not point back toward a distribution. Core may select a provider by its declared
storage name, but it must not construct a concrete JSON, SQL, Redis, fork, integration, or NMS
implementation. Commons points only to the JDK.

The `verifyProjectGraph` task enforces allowed project edges. Commons and Core compilation,
forbidden-import scanning, JAR ownership checks, Java 8 bytecode inspection, the Core
NMS/CraftBukkit source gate, and exact-revision NMS boundary checks enforce the extracted
boundaries.

## Stable entry points and implementation

The existing manager pattern remains the supported entry point:

```java
FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
Faction faction = fPlayer.getFaction();
```

Manager implementations may delegate to memory indexes and repositories, but this wiring is
hidden from callers. Types such as `MemoryFaction`, JSON records, SQL rows, and NMS adapters are
implementation details.

## Compatibility model

Gameplay calls one selected `CompatibilityAdapter` for Minecraft-version behavior and one composed
`PlatformRuntime` for server capabilities. Neither gameplay nor commands parse server names or
versions. The platform runtime loads every matching provider, resolves each capability by priority,
and reports the active layers through startup logging and `/f health`. Equal-priority conflicts,
missing required capabilities, and provider construction failures stop startup instead of selecting
a no-op.

## Migration strategy

The migration is incremental:

1. Establish documentation, fixtures, and baseline tests.
2. Create the foundational Gradle projects.
3. Extract the `Factions` and `FPlayers` lookup and lifecycle path without changing its API.
4. Complete and harden standalone JSON storage.
5. Introduce platform and compatibility capabilities.
6. Produce and certify Legacy and Modern distributions.
7. Extract integrations one at a time.
8. Add MySQL and Redis only after the foundation is stable.

Every slice must leave the reference distribution operational. Large, all-at-once rewrites are
not part of this plan.
