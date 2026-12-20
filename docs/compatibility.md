# Compatibility Policy

Check [the integration profiles](integrations.md) before selecting adapters. The current community source candidate awaits exact-server certification.

## Status

Local checks used the public build in isolated worlds without third-party plugins.
Full gameplay and integration certification is still pending.

| Server | Runtime | Verified locally |
| --- | --- | --- |
| Paper 26.4.1 build 74 (alpha) | Java 25 | Startup, faction creation, menu, claims, base selection, Faction Top, stale selections and reminders after restart |
| Paper 1.21.11 | Java 21 | Startup, health report, save and shutdown |
| Spigot 1.8.8, 1.12.2 and 1.16.5 | Java 8 | Two cycles of startup, health report, save, shutdown and JSON checks on each version |

## Distribution strategy

AtlasFactions produces two server JARs from one shared core:

| Distribution | Intended range | Purpose | Status |
| --- | --- | --- | --- |
| Legacy | Spigot 1.8.8, 1.12.2 or 1.16.5 | Java 8 shared platform with exact direct-NMS children | Initial adapters build; certification pending |
| Modern | Spigot/Paper 1.17.1+ | Java 17 Spigot baseline with direct versioned Paper layers | JAR builds; certification pending |

The split is not a split in faction features. Both distributions depend on the same core. A third
distribution may be introduced if a future Java, mapping, or server-loader boundary cannot be
handled safely inside the existing outputs.

Compatibility intentionally uses a small structure: Core defines one `CompatibilityAdapter` and
one provider interface; Legacy and Modern each have one provider and one adapter; every exact NMS
revision has one direct adapter. Platform separately composes a Bukkit baseline with matching fork
capabilities. Paper-specific direct calls are contained inside their versioned providers.

## Initial certification anchors

| Minecraft line | Distribution | Reason | Status |
| --- | --- | --- | --- |
| 1.8.8 | Legacy | Oldest intended release and `v1_8_R3` behavior | Local two-cycle smoke passed |
| 1.12.2 | Legacy | Major surviving pre-flattening server population | Local two-cycle smoke passed |
| 1.16.5 | Legacy | Last intended Legacy line | Local two-cycle smoke passed |
| 1.17.1 | Modern | First intended Modern line | API and bytecode verified; smoke pending |
| 1.20.4 | Modern | Last pre-1.20.5 runtime-mapping behavior | Adapter implemented; smoke pending |
| 1.20.5 or later transition | Modern | Mojang-mapped runtime transition | Public-API adapter; smoke pending |
| Current stable release | Modern | Forward development target | Public-API adapter; smoke pending |

Every exact NMS revision included in a distribution requires its own child project and
certification. Runtime NMS operations use direct calls; a reflective catch-all adapter is not a
supported range. Versions that use only stable public API may be certified as a compatible range
after representative tests.

At this checkpoint the Legacy provider accepts only `v1_8_R3`, `v1_12_R1`, and `v1_16_R3`.
Intermediate Legacy revisions fail provider selection deliberately until an exact child is added
and verified. The intended range is not treated as implemented by silently reusing a neighboring
revision.

## Server implementations

| Server | Policy |
| --- | --- |
| Spigot | Supported when the selected distribution and version are certified |
| Paper | Direct 1.17+ chunk and 1.18+ equipment layers build; live certification pending |
| Recognized Paper descendants | Use the matching Paper layer when their identity declares a known Paper lineage; live certification pending |
| Folia | Direct 1.19.4+ scheduler/region provider builds in Modern; live certification pending |
| Unknown forks | Safe Bukkit-compatible fallback where possible; no automatic support claim |
| Named custom forks | Supported only by a direct versioned child with a tested API contract |

Fork-native methods cannot be probed reflectively. Startup therefore combines the Minecraft
version with an explicit server-lineage contract, then applies every matching direct provider.
Priority resolves ownership only when two layers provide the same capability. Unknown forks do not
receive Paper-only behavior merely because they may happen to implement it. Fork-native APIs and
events remain isolated from the Bukkit baseline.

## Compatibility levels

- **Certified:** Automated and manual server tests passed for the released artifact.
- **Compatible:** Covered by a tested API-compatible range without direct NMS usage.
- **Best effort:** Expected to use the Bukkit fallback but not part of the release gate.
- **Unsupported:** Known to be unsafe, impossible to load, or outside the maintained range.

## Java policy

- Commons, Core, the Bukkit Platform baseline, JSON, Legacy compatibility, and the Legacy
  distribution use Java 8-compatible language and bytecode.
- The Modern compatibility provider and Modern distribution emit Java 17 bytecode. JDK 21 is used
  as the compiler where the current Paper development API requires it; compiler version and emitted
  bytecode version are verified separately.
- A distribution must not contain reachable classes with bytecode newer than its minimum runtime.
- Java toolchains are configured per Gradle project and tested in CI.
- Shared code must avoid `var`, records, pattern matching, switch expressions, and Java 9-or-newer
  collection factories while Java 8 remains the common target.

The shared Core and Bukkit-platform source is additionally compiled against the Spigot 1.8.8 API. The Modern adapter
compiles against Spigot 1.17.1. Complete artifact scans reject any Legacy class newer than class-file
version 52 and any Modern class newer than version 61. These gates prove API and bytecode boundaries;
they do not replace real-server certification.

## Plugin metadata

Legacy and Modern distributions contain separate `atlas-distribution.properties` metadata and
provider registries. The shared `plugin.yml` intentionally omits `api-version` so the Legacy
artifact can load before Minecraft 1.13. Modern assembly adds `api-version: '1.17'` and
`folia-supported: true`. This keeps Paper from applying legacy material conversions to
the Modern JAR. The Legacy descriptor omits both keys.

## Feature parity

Core gameplay is shared. A feature may differ only when the server cannot provide a required
primitive. Such differences must be recorded in the release compatibility table and exposed in
the startup capability report.

An unavailable optional presentation feature may be disabled. Claims, protection, permissions,
and storage must never silently degrade into unsafe behavior.

## Current capability limitations

| Capability | Legacy | Modern |
| --- | --- | --- |
| Materials | Legacy names and data values | Flattened Bukkit material names |
| Item data | Direct NBT for `v1_8_R3`, `v1_12_R1`, and `v1_16_R3` | `PersistentDataContainer` |
| Chunks | Synchronous Bukkit loading on the owner thread | Direct Paper 1.17+ async loading, Folia region-owned loading, or Bukkit fallback |
| Rich chat | Direct Spigot components through `AtlasMessage` | Direct Spigot components through `AtlasMessage` |
| Action bar | Direct position-2 chat packet on `v1_8_R3`, disabled on other Legacy revisions | Spigot action-bar API |
| Equipment packets | Direct viewer-only armor updates on `v1_8_R3`, disabled on other Legacy revisions | Direct on Paper 1.18+; disabled on Spigot and Paper 1.17 |
| Player heads | Direct NMS texture properties for the three initial exact revisions | Direct Paper/Folia profile properties; plain-head fallback on Spigot |
| Colored particles | Direct NMS packets for the three initial exact revisions | Bukkit colored-dust API |
| Scheduling | Managed Bukkit scheduler | Managed Bukkit scheduler or direct Folia global/region/entity scheduler |

Unavailable optional capabilities appear in the startup report and their tasks are not scheduled.
Missing materials, item data, chunks, messages, or scheduling are startup failures.

The Paper API is compile-only. `:platform:paper-v1_17` compiles against Paper 1.17.1 and calls
`World#getChunkAtAsync` plus the player-profile head APIs directly. `:platform:paper-v1_18`
compiles against Paper 1.18.2 and calls
`Player#sendEquipmentChange` directly. The providers are additive to the Bukkit baseline, and
`:platform:folia` compiles against Folia 1.19.4 and directly owns global, region, and entity
scheduling. Artifact verification requires all five Modern platform service entries while rejecting
Paper and Folia API classes from the shaded JAR. A future GemSpigot or other custom-fork adapter must follow the
same model; no support is claimed without its real API artifact and compatibility range.

## Optional integration compatibility

| Integration | API line | Compile anchor | Distribution packaging | Status |
| --- | --- | --- | --- | --- |
| LuckPerms | 5.x | Official `net.luckperms:api:5.4` | Legacy and Modern | Direct adapter builds; live test pending |
| Vault permissions | 1.x | Official VaultAPI 1.7.1 | Legacy and Modern | Direct adapter builds; live test pending |
| Vault economy | 1.x | Official VaultAPI 1.7.1 | Legacy and Modern | Direct adapter builds; live test pending |
| CombatTagPlus | 1.x | Checksum-locked CombatTagPlus 1.3.1 | Legacy and Modern | Direct adapter builds; live test pending |
| PlaceholderAPI | 2.x | Official PlaceholderAPI 2.11.5 | Legacy and Modern | Direct adapter builds; live test pending |
| EssentialsX | 2.18+ within 2.x | 2.18.0.0 and 2.21.2 API compilation | Legacy and Modern | 2.22.0 home teleport and Bukkit fallback checked on Legacy, GemSpigot 1.8.8 and Java 25 |
| CoreProtect | API 5+; plugin 2+ | Checksum-locked CoreProtect 2.12.0 / API 5 | Legacy and Modern | Direct block-history adapter builds; live test pending |
| PrinterMode | 1.6+ within 1.x | Checksum-locked PrinterMode 1.6-SNAPSHOT event API | Legacy and Modern | Direct listener adapter builds; live test pending |
| AtlasStacker/MobStacker | 1.x | Checksum-locked MobStacker 1.0-SNAPSHOT API | Legacy and Modern | Direct stack/event adapter builds; live test pending |
| AdvancedSpawners | 1.x-3.x | Checksum-locked AdvancedSpawners API 3.3 line | Legacy and Modern | Direct stack-count adapter builds; live test pending |
| FactionsKore | 0.4+ within 0.x | Checksum-locked FactionsKore 0.4 and stacker 1.0 APIs | Legacy and Modern | Direct stack-count adapter builds; live test pending |
| WorldGuard | 6.x | Local WorldGuard 6.2 and WorldEdit 6.1 APIs | Legacy and Modern | Direct adapter builds; live test pending |
| WorldGuard | 7.x | Official WorldGuard 7.0.7 and WorldEdit 7.2.7 APIs | Legacy and Modern | Direct adapter builds; live test pending |

LibsDisguises is retired and is not a supported optional integration in either distribution. A
future Atlas-owned disguise engine must be implemented and certified separately. The existing
plain-string faction value remains storage-compatible but has no active runtime behavior.

WorldGuard major versions are selected once during startup. Unknown major versions do not reuse a
neighboring adapter. Both adapter projects emit Java 8 bytecode so either distribution can safely
carry them, and neither distribution bundles the WorldGuard or WorldEdit implementation.

Permission-provider majors are also selected once at startup. LuckPerms 5 is preferred over Vault
1 for primary-group metadata. Unsupported or failed providers fall back to Bukkit permission-node
handling without granting access or preventing unrelated faction gameplay. Both permission
adapters emit Java 8 bytecode, and neither distribution bundles LuckPerms or Vault API classes.

Economy selects Vault 1 once during startup and requires a registered, enabled economy service.
Provider absence or failure disables economy mutations without disabling unrelated faction
gameplay. AtlasFactions does not directly select the historical unfinished CoinEngine hook;
economy implementations integrate through Vault. The adapter emits Java 8 bytecode and neither
distribution bundles Vault or an economy implementation.

CombatTagPlus major 1 is selected once at startup using the exact plugin name. Its dependency JAR
is a compile-only input owned by the isolated adapter and is not bundled. Absence retains the
established untagged fallback; an active-provider lookup failure is treated as tagged so unknown
combat state cannot retain faction flight. The direct adapter builds for both distributions, but
CombatTagPlus 1.3.1 remains uncertified until the live matrix runs.

PlaceholderAPI major 2 is selected once during startup. AtlasFactions registers the
`factionsuuid` internal expansion and removes it during shutdown. Absence or failure preserves
unmodified text. The direct adapter emits Java 8 bytecode, neither distribution bundles
PlaceholderAPI, and 2.11.5 remains uncertified until registration, relational values, reload, and
shutdown pass on a live server. MVdWPlaceholderAPI is not a supported integration because the
baseline contained no active Atlas registration and no lifecycle-safe adapter has been defined.

Both profiles include the Java 8 adapter for EssentialsX 2.x from 2.18 onward. The public build
uses the 2.21.2 API. The extended build compiles against 2.18.0.0 and checks the same source
against 2.21.2. Install EssentialsX separately. Without a usable provider, Bukkit handles
teleports and visibility. Active vanish failures hide the player. GalacticEssentials is unsupported.

On GemSpigot 1.8.8 with Java 25, Legacy b198 selected EssentialsX 2.22.0 and used its home
teleport. Removing EssentialsX restored the Atlas warmup. Both runs checked FatalityChat
0.16.0 public messages, private faction chat and relation colors on inline inventory previews.
This check covers the Legacy setup above. The oldest supported API and Modern still need
separate runtime verification.

Spawner providers are selected in the established priority order: AtlasStacker/MobStacker,
AdvancedSpawners, FactionsKore, then native Bukkit. An absent or failed provider returns a safe
stack count of one, while an unsupported installed provider does not prevent a lower-priority
supported provider from starting. AtlasStacker's custom entity, spawner, and stacked-death events
are lifecycle-owned by its versioned adapter. DIMM/ArkJS, MobExtras, GalacticStacker, and stale
SilkSpawners metadata are retired and unsupported.

CoreProtect is selected only when the detected plugin is enabled, its plugin version begins at 2
or newer, its main class is compatible, and its runtime API reports version 5 or newer. The API's
minimum-version contract permits newer releases to retain the adapter while an older API is
rejected during construction. Lookup failures return no block-history rows and disable no
unrelated gameplay. The faction inspect command is registered only while the adapter is active.

PrinterMode 1.6 or newer within the 1.x line is selected once during startup. Its direct adapter
owns the external enable listener and unregisters it during shutdown. The neutral Bukkit policy
cancels printer enable while the player's faction is being raided; policy failures cancel the
event and log once. Joseph GenBuckets, Savage GenBuckets, and SupremeHoes are retired and
unsupported.
