# Testing Strategy

## Duties and attendance smoke test

With two regular accounts, follow the [shift example](features/duties.md). Try a check from the wrong location and repeat a valid check during cooldown. Verify that only the successful check advances a single shift. Use a short event window to test an early, on-time and late check-in.

Submit a manual duty, open the team review screen and remove the reviewer's permission before clicking. Restore access, approve it once and restart. Confirm the completion, group order and any configured credit survive. On Folia, have two officers review the same submission from different regions. Verify one decision. Check the linked Gateway totals with sharing enabled, then disable sharing and let the next sync remove the views.

- With a member named `All`, confirm `/f tasks assign all 30 high Repair` creates no records. Repeat with `player:All` for one assignment and `*` for one per regular member.
- Enable inactivity notices with an inactive member and no eligible reviewer online. Sign in as a reviewer. Check for a single notice on the next minute tick and no repeat on the following tick. Save and restart with no assignments. Confirm the cooldown lasts until 24 hours after delivery.
- Test upgrades with stock contribution cards from before checks and before duties. Confirm both gain the missing lines and a customized card stays unchanged.
- Enable duty rewards and set a quest to unlock at the next level. Complete a mission and a duty with one action that reaches that level. The quest should unlock at zero progress. Repeat with a wall check.
- The automated tests pause checks and mission contributions across deadlines and concurrent saves. They also move the test clock back before approval, save the pending submission and retry after the clock catches up.

## Recruitment smoke test

List a faction and a factionless player using the [recruitment walkthrough](features/recruitment.md). Filter the directories, apply, add a private note and restart. Verify the player sees their answers but cannot see the note. Withdraw while a recruiter has the old review open, then reapply. The stale click must leave the new application pending. Reserve a roster spot, accept and check the invitation before joining. Confirm the profile stays hidden after leaving. With sharing enabled check both faction API views for counts and the absence of private fields.

Repeat the invitation using `/f invite Alex` and `/f lff invite Alex`. A failed roster check must leave the application open. After a successful invitation, only the inviting faction's count should drop. Disband a team with a shortlisted applicant and verify the slot is free after a restart. On Folia, invite different players to the same team from separate regions and check both the invitations and the audit log after saving.

With one application question, list both `Ember` and an imported faction named `Ember North`. Click **Apply to faction** on the latter. Check that neither inbox changes until you answer the suggested command and that only Ember North receives the answer. Withdraw from the card. Repeat with the tag reassigned before you reply and verify that neither faction receives an application.

Start a note from an application card. Withdraw and reapply before sending the suggested command. Verify the new application has no note. Open the new card and save a fresh note. If two applicants share a saved name, check that a note from the offline player's card reaches only that application.

Test with `recruitment.profiles` on and `recruitment.listings` off. Verify that an authorized recruiter can invite from a profile or with `/f lff invite Alex` while the faction directory stays hidden. Repeat an unblock on a live listing and check that its deadline stays the same. Remove a region from the choices, reload, and verify that publishing a draft with the old region fails until the owner clears or replaces it.

## Status

The community candidate requires the full release gate and an exact-server smoke run. Historical runs apply to their recorded artifacts.

## Local verification commands

Run every server-free verification layer and the structural compatibility gates with:

```text
bash ./gradlew check --console=plain
```

Run the stricter release-candidate gate to write checksums for Legacy, Modern and AtlasGateway.

```text
bash ./gradlew clean releaseCheck --console=plain
```

Run the complete multi-project build with `bash ./gradlew buildAll --console=plain`. Run an individual
layer with `test`, `mockTest`, or `serverHarnessTest`. `testAll` includes Core, storage, compatibility,
platform-fork, NMS, and integration tests. Core unit, MockBukkit, and server-harness reports are
written under `core/build/reports/tests`; JSON reports are under
`storage/json/build/reports/tests`. All test tasks use JUnit 5,
stop after the first failure, and reject an otherwise successful run that contains skipped tests.

Tests use temporary directories and synthetic data. They must not read or overwrite a developer's
server data directory.

## Wiki verification

Run [the wiki checks](contributing.md#preview-the-wiki) independently with `npm run docs:check`.
The existing verification workflow runs the wiki and Modern jobs separately. Both work locally
without a GitHub account. Gradle requires no Node installation.

## Command and gameplay tests

Run `./gradlew mockTest` from the repository root with JDK 21. It runs all the MockBukkit
scenarios once. No Minecraft server, online account or GitHub Actions runner is required.
For a shorter feedback loop, choose the task that covers your change.

| Local command | What it checks |
| --- | --- |
| `./gradlew testCommands` | Registered paths and aliases, arguments, access checks, tab completion, messages and menus |
| `./gradlew testPermissions` | Bukkit grants and denials, permission kits, console access, membership, roles, faction actions and bypass |
| `./gradlew testGameplay` | Multi-player scenarios, claims, raids, resources, rewards, protection events and scheduled tasks |

Dashboard scenarios exercise each shortcut, territory and permanent faction restrictions,
access changes during clicks, pagination, starting factions and alt visibility. Activity tests
cover faction transfers during ranking and mission progress, changes to alt status, and delayed
events, saves and menu refreshes across day and week boundaries. The JSON suite checks that
saved totals survive a restart alongside unrelated feature data without restoring open sessions.

Run `./gradlew :core:mockTest --tests '*UpgradeAndShieldAccessTest' --tests '*EssentialsProtectionTest'`
to check competing Vault purchases, permissions revoked during purchases and shield confirmations,
home deadlines across reconnects, registered EssentialsX aliases, competing command
owners and claim changes during `/back`.
Run `./gradlew :integrations:essentialsx-v2:test` for metadata, warmup identity, safe landings
across a claim boundary, late redirects and overlapping or cancelled warps. The tests
include a warp that EssentialsX moves onto the saved return point and a cancelled warp
followed by a return to the same block. The core tests distinguish self-targeted
`/back` requests from requests to move another player.

Run `./gradlew :core:mockTest --tests '*MemberMenuAccessTest' --tests '*MembershipTest'`
to check revoked inventory, dispenser and mission access, including an in-progress spin.
The menu tests also cover resizing a chest during a staff preview, revoking vault access
before a click or refresh, disabling a live TNT balance and losing access during a base scan.
Run `./gradlew :core:mockTest --tests '*TntDispenserTest' --tests '*ResourceCommandsTest'`
for partial chunks, strict top-ups, full dispensers, matching stacks, competing transactions
and vault capacity. The menu tests lower the radius while the panel is open and check
both transfer directions before and after refresh.
The concurrency test runs a competing balance change on a second thread
and keeps inventory access on the mock server thread.
The membership cases cover both alt invitation routes, regular roster requirements,
grace periods and permission changes during admission.

Run `./gradlew :core:mockTest --tests '*DefenseChecksTest'` to exercise location checks, shared
cooldowns, missed deadlines, pause rules, menu access, configuration upgrades and rankings.
`JSONFactionsStoreTest` covers check history, restart cooldowns and malformed records.

Run `./gradlew :core:mockTest --tests '*CoordinationTest' --tests '*RaidGameplayMockTest'`
to check alert recipients, presets, cooldowns, raid openings, navigation, compass restoration,
menu restrictions and reloads. These cases force a roster change during recipient selection
and two competing raid openings for the same pair. They simulate a scheduler without ownership
at shutdown. Repeat those scenarios on a live Folia server before release. The storage tests also cover bounded alert history and reject
malformed entries. On a live server, check coordinate suggestions, titles, sound names and
action-bar rendering with two players in the same world and then in different worlds.

The focused tasks overlap. Run `./gradlew :core:mockTest --tests '*TerritoryTest'` to replay a
single class. Open `core/build/reports/tests/<task>/index.html` for the test names, timings and
failures. The standard `checkModern`, `check` and `testAll` tasks already include `mockTest`.

### Adding a command or changing a permission

1. Review the command's aliases, arguments, allowed senders, permission node, faction action
   and lock behavior against [the command list](https://github.com/ElapsedDev/AtlasFactions/blob/main/core/src/mockTest/resources/commands.txt).
   Edit the affected rows when the change is intentional. The tests read the live command
   tree and fail on unexpected changes to the list.
2. Add a scenario under [mockTest](https://github.com/ElapsedDev/AtlasFactions/tree/main/core/src/mockTest/java/com/massivecraft/factions).
   Dispatch the command as a player with the required access. Assert the resulting state,
   message or inventory. For a denied or cancelled action, check that state stays unchanged.
3. For a deadline, use `advance(Duration)` to move the gameplay clock instantly. Use `ticks(n)`
   to run the scheduler and advance time by 50 ms per tick. Check both sides of the deadline.
   Each scenario starts with a fresh mock server and restores the system clock on shutdown.

Routing tests use the command lock to check valid argument counts without triggering staff
actions. Separate scenarios check [pending invitations](features/invitations-and-bans.md),
[alt list](features/alternate-accounts.md) pagination and access changes while the menu is open. The tests
register `inspect` on a mock server to check its routing and toggle. A live provider is still
needed to verify block history. Real economy transfers, platform scheduling and exact server
versions require separate integration checks.

## Storage and gameplay regression checks

Run the storage regressions and the focused MockBukkit cases from the repository root.

```sh
./gradlew :storage:json:test --tests '*PersistTest' --tests '*VersionedJsonFileTest' \
  --tests '*JSONFactionRecordsStoreTest' --tests '*JSONBoardStoreTest'
./gradlew :core:mockTest --tests '*Competitive*' --tests '*RaidGameplayMockTest' \
  --tests '*RewardsMockTest' --tests '*FactionsPluginMockLifecycleTest'
./gradlew :core:test --tests '*SpawnerIntegrationSafetyTest'
```

| Test class | What it protects |
| --- | --- |
| `PersistTest`, `FactionsPluginMockLifecycleTest` | Detached validation, repeated autosaves, queued snapshots and intentional reloads |
| `JSONFactionRecordsStoreTest` | Distinct role and rotation payloads, strict action validation and subsequent saves |
| `VersionedJsonFileTest` | Valid live bytes on I/O failure, quarantine-only state and recovery from corruption |
| `JSONBoardStoreTest` | Interrupted replacements, legacy first-save retries, invalid markers and conflicting owners after a downgrade |
| `CompetitiveClaimsMockTest` | Shared raid limits, permanent land, competing overclaims, revoked access and region cleanup |
| `RaidGameplayMockTest` | Concurrent starts, phase boundaries, refresh, configuration reload, two-sided history and legacy lore |
| `CompetitiveScansMockTest`, `SpawnerIntegrationSafetyTest` | Missing worlds, failed stack and chunk reads, lease release, pending limits, retries and disbanding |
| `CompetitiveRankingMockTest` | Stable ties, scoring calls, tag changes, reloads and single current-value announcements |
| `RewardsMockTest` | Cancelled events, reward re-entry, stacked events, pricing and Bukkit command-map rejection versus executor failure |

### Live gameplay checklist

Use disposable worlds with the target plugins and scheduler. Repeat the cross-region cases on Folia.

1. Have two officers start raid claims in separate regions at the same time. Check the combined
   allowance, restart before expiry and confirm only temporary chunks disappear at the deadline.
2. Cancel an unclaim and deny a build with the server's protection plugin. Check base membership
   and mission progress. Complete a mission with the spawner provider and check for a single reward.
3. Start raids against two bases at once with one attacker. Confirm one timer, refresh it
   in its final phase, let it expire and compare both histories after restart.
4. Test every shop command as console. Check delivered items, point balances and review logs for
   missing commands, rejected first commands and failures partway through a purchase.
5. Compare known block, item and stacked spawner counts with `/f top` and `/f ptop`. Take a test
   world offline, verify the prior score and warning, restore the world and require a complete
   update and verified placeholders before awarding prizes.

## Current automated coverage

- Missing-file behavior and load/save round trips for factions, players, board claims, faction
  action records, and miscellaneous data.
- Format 0 loading, format 1 envelopes, ordered field migrations, post-load defaults, strict store
  validation, and refusal of unknown future formats.
- Opaque namespaced feature-data preservation through faction, player, and global-state load/save
  cycles, including the player record copy path.
- Recursive JSON tree-copy detachment against the Gson 2.2.4 compatibility surface.
- Dormant faction disguise-string preservation through load/save after retirement of the external
  disguise runtime, so later downgrades do not lose the former value.
- Commons number formatting, pagination bounds, random-number bounds, time wrapping, duration
  formatting, Roman numerals, and bold-text widths.
- Temporary-file interruption, failed replacement, one-generation backup creation, validated
  recovery, corrupt-file quarantine, non-file path rejection, and unrecoverable live-plus-backup
  failure.
- Faction lookup by ID and normalized tag, color/punctuation normalization, stale-index repair,
  special factions, new faction IDs, and save snapshots.
- Player lookup by UUID, player, and offline player; concurrent create-once caching; removal; and
  read-only collection exposure.
- Runtime claim parsing, lookup, counts, per-world counts, malformed claim filtering, and portable
  save format.
- Stale menu-executor removal, invalid player-faction and orphaned-claim repair, preservation of
  valid claims, and Bukkit chunk leases that never release chunks loaded by another owner.
- Relation resolution, role ordering and aliases, and faction permission assignment and lookup.
- Duplicate and unconfigured manager initialization, active-lifecycle access, shutdown flushes,
  safe shutdown before initialization, and post-disable manager rejection.
- The 379-line manager signature, Commons/Core class ownership, forbidden Commons/Core
  dependencies, and Java 8 class-file versions.
- `plugin.yml` entrypoint, version, root command, alias, and permission hierarchy.
- Critical `config.yml` defaults, including JSON as the standalone storage backend.
- Full MockBukkit enable/disable lifecycle, JSON backend selection, manager availability, root
  command registration, task/executor/writer shutdown, online-player lookup, and live Bukkit
  statistics.
- Lifecycle startup rollback, reverse-order and failure-isolated cleanup, bounded executor lanes,
  thread naming, queue rejection, and post-shutdown work rejection.
- Detached JSON snapshots, ordered cross-file writes, same-file revision coalescing, bounded queue
  rejection, synchronous failure propagation, and shutdown flushing.
- Tick partition balance, unique membership, full-cycle coverage, removal, and stable cycling.
- A source audit that rejects common-pool futures, unmanaged gameplay threads/executors/timers,
  parallel common-pool streams, and direct scheduler bypasses.
- A shared-platform boundary audit that rejects direct CraftBukkit and NMS coupling.
- A configuration boundary audit that rejects direct gameplay `getConfig()` access and configured
  ItemBuilder construction outside AtlasConfig and the deprecated compatibility bridge.
- Detached configured-item creation, hot-reload catalog replacement, last-valid/default behavior,
  and deprecated ItemBuilder bridge behavior without a second configured-item cache.
- Dynamic user-defined shop-item publication without enum changes, rejected-definition fallback,
  and equivalent Legacy/Modern colored-pane material handling.
- An exact-NMS boundary audit that rejects reflection and imports from a different server revision.
- Integration dependency-name filtering, leading-major parsing, provider priority, unsupported and
  ambiguous selection, construction failure wrapping, null-adapter rejection, and immutable typed
  construction services.
- Direct WorldGuard 6 and 7 provider ranges, shared-source optional-API isolation, reflection and
  cross-generation source gates, merged provider descriptors, and rejection of bundled WorldGuard
  or WorldEdit classes.
- Direct LuckPerms 5 and Vault 1 provider ranges, merged permission-provider descriptors, Java 8
  adapter packaging, and rejection of bundled LuckPerms or Vault API classes.
- Direct Vault 1 economy provider range, merged economy-provider descriptor, Java 8 adapter
  packaging, and rejection of bundled Vault API classes.
- Non-null permission fallback, preserved hook descriptors, Bukkit-authoritative command checks,
  local permission descriptions and denial messages, group-metadata failure isolation, and
  permission lifecycle reset.
- Region behavior when WorldGuard is absent, configured-required absence during MockBukkit startup,
  fail-closed runtime query results, per-operation failure log limiting, and lifecycle reset.
- Non-null economy fallback, preserved hook descriptors, lifecycle reset, finite and non-negative
  amount validation, successful short-form balance modification, failed-deposit refund, and
  rate-limited runtime provider failure isolation.
- Direct CombatTagPlus 1 provider range, exact soft-dependency name, merged combat-provider
  descriptor, non-null absent fallback, lifecycle reset, preserved hook descriptors, fail-closed
  runtime lookup, log limiting, local-API isolation, and rejection of bundled CombatTagPlus classes.
- Direct PlaceholderAPI 2 provider range, exact soft-dependency name, merged placeholder-provider
  descriptor, non-null original-text fallback, absent-plugin lifecycle, preserved resolver methods,
  faction/no-faction values, malformed-index handling, one-time runtime failure reporting,
  optional-API isolation, and rejection of bundled PlaceholderAPI classes.
- Direct EssentialsX 2.18+ provider range, major/minor parsing, exact soft-dependency name, merged
  provider descriptor, non-null Bukkit fallback, absent-plugin lifecycle, preserved hook/facade
  descriptors, exact `/back` matching, operation-specific runtime fallbacks, one-time logging,
  retired Galactic source isolation, and rejection of bundled Essentials API classes.
- Both Legacy and Modern artifact checks require the EssentialsX provider in every profile.
  The default build compiles against 2.21.2. The extended profile also checks 2.18.0.0.
- Direct AtlasStacker/MobStacker 1, AdvancedSpawners 1-3, and FactionsKore 0.4+ provider ranges;
  exact retained/retired soft-dependency metadata; non-null Bukkit count fallback; invalid-count
  normalization; lifecycle reset; facade compatibility; merged provider descriptors; direct API
  isolation; and rejection of bundled approved or retired spawner APIs.
- Direct CoreProtect plugin/API range validation, neutral history records, unavailable and failed
  lookup behavior, one-time logging, inspect-command activation, lifecycle state, service
  descriptors, shared-source isolation, and rejection of bundled CoreProtect classes.
- Direct PrinterMode 1.6+ provider range, policy allow/deny behavior, fail-closed exceptions,
  adapter-owned listener cleanup, lifecycle state, test-only stripped-API fixture, service
  descriptor, and rejection of PrinterMode plus retired GenBuckets/SupremeHoes APIs.
- Minecraft version parsing, required-versus-optional capability policy, provider priority,
  unknown-provider rejection, ambiguous-provider rejection, and compatibility lifecycle cleanup.
- Legacy and Modern provider ranges plus material-name and legacy-data conversion.
- Direct Paper 1.17 and 1.18 provider ranges, recognized Paper-descendant selection, plain-Spigot
  fallback, direct Folia 1.19.4+ selection, provider priority, capability reporting, player-profile
  ownership, and direct equipment classification.
- A fork-source boundary that rejects reflective dispatch, prevents direct Paper/Folia calls from
  entering the shared baseline, and requires each versioned child to retain its owned direct call.
- Full shared-Bukkit compilation against Spigot 1.8.8 and Modern-adapter compilation against
  Spigot 1.17.1.
- Direct item-data and colored-particle module compilation against BuildTools-provided Spigot
  1.8.8, 1.12.2, and 1.16.5 implementations.
- Complete Legacy Java 8 and Modern Java 17 artifact bytecode scans, exact provider service files,
  distribution metadata, rejection of cross-distribution provider leakage, and rejection of
  bundled Paper APIs.
- Console execution of `/f version`, administrator `/f health`, and `/f save`, including a
  non-administrator permission rejection for the health command.
- Real-server harness argument, EULA, executable, storage-output, and fatal-log validation.

The tests found and now protect defects in permission-map attachment, optional-economy startup,
console command responses, manager lifecycle state, normalized lookup indexes, mutable collection
exposure, and cross-project API ownership.

## Synthetic storage fixtures

Synthetic format 0 fixtures live under
`storage/json/src/test/resources/fixtures/storage/current`:

```text
manifest.json
factions.json
players.json
board.json
faction_actions.json
misc_data.json
```

They contain fixed fictional IDs, timestamps, world names, balances, claims, and records. They are
not copied from a live server. The fixtures represent the unwrapped JSON shape that the new engine
treats as format 0; round-trip tests verify that their next save writes the format 1 envelope.
AtlasFactions has no deployed data yet, so there are no release-derived legacy fixtures at this
stage.

Once a public release writes server data, each supported storage format must retain a sanitized
fixture or an equivalent generated compatibility case. A format change must add a migration test
and a downgrade/export compatibility test before release.

The runtime and fixture tests share `PersistenceGsonFactory`. This keeps adapter configuration in
one place and prevents the test serializer from drifting away from the plugin serializer.

Some `FPlayer` getters intentionally query the live Bukkit server. Storage tests verify the raw
persisted values for those fields rather than pretending that the getters are server-free. Live
behavior belongs in the server-backed layers below.

## Test layers

### Pure JUnit

Use pure JUnit for domain behavior, managers, storage contracts, serialization, configuration, and
other code that does not require a running Bukkit server. This is the fastest gate and runs on
every build.

### Mock server

The `mockTest` task uses MockBukkit `4.35.0`, pinned to the same Paper `1.21.4` API as the current
reference build. It verifies modern Bukkit-facing lifecycle, player, integration-degradation, and
command behavior. It also verifies that optional WorldGuard absence is safe, configured
WorldGuard protection refuses an absent dependency, and absent external permission providers keep
Bukkit checks active. It is a development aid, not proof that Minecraft 1.8, NMS, WorldGuard,
LuckPerms, Vault, CombatTagPlus, PlaceholderAPI, or EssentialsX behavior works on a real server.
Legacy MockBukkit code is too old to serve as the compatibility certificate for the planned Legacy
distribution.

### Legacy EssentialsX and FatalityChat

Use an isolated GemSpigot 1.8.8 server on Java 25 with Legacy b198, EssentialsX 2.22.0,
FatalityCore, FatalityCosmetics and FatalityChat for Gem. Check the startup log for
`essentials: ACTIVE`, `adapter=essentialsx-v2` and FatalityChat relation color registration.
Set the EssentialsX delay to zero and leave the Atlas home warmup at five seconds.

1. Create a faction, claim land, run `/f sethome`, move away and run `/f home`. Check the
   destination and that EssentialsX takes the teleport without the Atlas warmup.
2. With a member and an outsider connected, send a public message and a message containing
   `[inv]`. Both clients should get one copy with a clickable preview and the appropriate tag color.
3. Switch to `/f chat f`. Only the member should see the next message. Use `/f chat p` to return.
4. With teleport safety enabled, arrange a saved `/back` location beside a claim boundary.
   Obstruct it so the safe spot is in the other faction's claim. Check that the move is
   cancelled, then verify an unrelated warp still works.
5. Restart without EssentialsX. Check for `essentials: ABSENT` and repeat with a fresh faction.
   Verify that the five-second Atlas warmup returns and chat behavior stays the same.

### Paper calendar versions

`mockTest` runs `PaperVersionStartupTest` in a separate JVM so earlier tests cannot
initialize the XSeries version cache. Run `./gradlew :core:paperStartupTest` to repeat
that check alone. The mock reports Paper 26.4.1 version strings and uses the pinned
Paper 1.21.4 API. The gameplay tests exercise an unmapped held item against both
container and build permissions.

`./gradlew verifyModernArtifact` checks the packaged API declaration and rejects a
direct `InventoryView` reference in the player listener. Older Modern servers expose
that type as a class and newer servers expose it as an interface.

On an isolated Paper server, include a priced block and a spawner in a selected chunk.
Run `/f top update` as an operator and check the potential value for both. Repeat after
a restart. A spawner-only test can miss incorrect material conversions.

### Real server smoke test

The `serverSmokeTest` task implements the real-server harness. It does not run as part of `check`
and does not download or modify a server installation. It requires a local server JAR and explicit
confirmation that the Minecraft EULA has been accepted:

```text
bash ./gradlew serverSmokeTest --console=plain \
  -Patlas.serverJar=/absolute/path/to/server.jar \
  -Patlas.acceptMinecraftEula=true
```

Optional settings:

```text
-Patlas.serverJava=/absolute/path/to/java
-Patlas.serverStartupTimeout=300
-Patlas.serverShutdownTimeout=60
-Patlas.serverMaxMemory=1024M
-Patlas.pluginJar=/absolute/path/to/AtlasFactions-Legacy-or-Modern.jar
```

Each invocation creates a unique directory under `build/server-smoke`; it never reuses or deletes a
real server directory. The task builds and copies the shaded plugin, writes isolated server
configuration, chooses an available local port, and then:

1. Start the server with an isolated data directory and bounded timeout.
2. Confirm AtlasFactions selected JSON and completed its storage checks.
3. Run `/f version` and require its expected player-facing response.
4. Run `/f health` as console and require the administrator report header.
5. Run `/f save` and require save confirmation.
6. Stop cleanly and verify the process exit.
7. Require all five format 1 JSON envelopes and the three system factions.
8. Restart the same generated server directory and repeat the checks.
9. Fail on plugin enable/disable errors, missing classes, task exceptions, timeouts, or non-zero
   exits while allowing documented optional-integration warnings.

Successful runs retain both console logs, generated data, copied plugin, metadata, and a
`SMOKE_TEST_PASSED.txt` marker in the unique run directory. Failed runs retain the same artifacts
without the success marker.

When `atlas.pluginJar` is omitted, the task uses the Modern artifact. Supplying the Legacy artifact
allows the same two-cycle harness to certify a Legacy server anchor. Mock tests and a convenient
interactive server launcher do not replace this process. A
Minecraft version is supported only after its real-server row passes.

## Remaining live-server gate

- Add focused listener and event cases where MockBukkit implements the required platform behavior.
- Run `serverSmokeTest` on every remaining compatibility anchor.
- Record intentionally preserved behavior discovered during the server runs.

The [compatibility matrix](compatibility.md#status) records local checks for each tested
server version. The harness can test either distribution through `atlas.pluginJar`.

## Faction progression

Run `./gradlew :core:mockTest --tests '*ProgressionTest'` for shared rewards, time zones,
streaks, concurrent credit, role changes and menu navigation. These scenarios also cover one action
finishing a mission and unlocking a quest, competing point purchases and target changes during a
quest. The full release check exercises shop gates, JSON recovery, snapshots after reward edits,
the packaged Gateway and webhook subscriptions.

Run the focused achievement, perk and warp checks with the following commands.

```sh
./gradlew :core:mockTest --tests '*FactionRewardsTest' --tests '*PerkWarpTest'
./gradlew :core:mockTest --tests '*CompetitiveRankingMockTest' --tests '*CompetitiveScansMockTest'
./gradlew :storage:json:test --tests '*JSONFactionsStoreTest' --tests '*JSONFPlayersStoreTest'
```

These tests cover seasonal and permanent rewards, unique contributors, verified leads, raid locks,
perk restrictions, shop prices, warp capacity and JSON recovery. Travel scenarios include retries,
timeouts, destination changes, interrupted trips, declined payments and refunds. The gameplay
tests simulate the economy provider and EssentialsX. For a live release check, confirm the balance
after a cancelled paid warp and verify the home delay with your installed teleport provider.

## AtlasGateway

Run `./gradlew :gateway:test` for request authentication, replay checks, scope enforcement,
SQLite restart and delivery tests. Run `./gradlew :core:mockTest --tests '*GatewayBridgeTest'`
for plugin command, privacy, event and connection coverage. These tests start a packaged gateway
process and temporary loopback listeners. They cover long-outage key revocation, rate limits before
storage access, file-only configuration, signing, subscription timing, joins, link discovery, request
deadlines and oversized snapshots. They also exercise leadership handbacks, delayed snapshots,
partial sync recovery, pending approvals, bounded request history and malformed deliveries.
The test JVM strips gateway deployment overrides. No external
service or Discord credentials are required.
The full gate runs both groups. A production TLS proxy, Pterodactyl deployment, Discord channel and
real Minecraft server still need operator acceptance testing.

## Raid reports and historical standings

The mock gameplay tests exercise both dashboard entries, timer renewals, cancelled hits, opposing kills inside the base, staff confirmation and missing valuation data. The history tests cover scan completion, ties, gaps, growth windows, rank movement, payout deadlines and invalid configuration. JSON tests round-trip active and completed reports. The gateway suite checks opt-in snapshots, key ownership, unavailable sections and webhook selection.

The regression tests create a faction mid-scan, move the clock backward and load a sample dated ahead of the current scan. Menu tests change command restrictions between a click and its scheduled action. Storage tests end a raid while a save is in progress, check both sides after reload and exercise missing report fields with and without a valid backup.

`GatewayBridgeTest` pauses a snapshot while a faction is both attacking and defending, then ends
the defense on another thread. It checks that the timer and reports agree, both factions receive
the same history and capture can finish while the raid notification waits for the bridge.

For a server smoke test, open a raid with two test factions, confirm a breach once as staff and compare both sides after a restart. Run two complete valuation rounds, inspect `/f top history` and compare two tags. Check privacy with a separate faction key before allowing production subscriptions.
