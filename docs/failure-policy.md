# Failure and Degraded-Mode Policy

## Principle

AtlasFactions must not remain apparently healthy while storage, protection, permission, or version
requirements are broken. Failure behavior is based on the responsibility of the component.

## Component classes

| Component | Example | Failure behavior |
| --- | --- | --- |
| Data critical | Selected JSON or MySQL backend | Stop startup before gameplay is registered |
| Security critical | Claim protection or required permission check | Fail closed or stop the affected feature |
| Required platform | Required scheduler or item-data capability | Stop startup with a diagnostic |
| Optional gameplay | Optional mission integration | Disable that integration or feature |
| Cosmetic | Particles or optional presentation | Disable the cosmetic capability |

Fail closed means denying the protected operation while the decision cannot be made safely. It
does not mean silently treating the operation as allowed.

## Startup phases

Startup follows explicit phases:

1. Validate Java, server, distribution, configuration, and data directory.
2. Select and validate the storage backend.
3. Load and migrate persistent state.
4. Resolve required platform capabilities.
5. Detect and initialize optional integrations.
6. Register commands and listeners.
7. Start repeating tasks.
8. Print a capability and health report.

If phases 1 through 4 fail, later phases do not run. Partial registration must be rolled back.

Modern fork selection is conservative. A recognized Paper lineage selects the highest compatible
direct providers: Paper 1.18 or newer receives chunk, player-head, and equipment capabilities,
Paper 1.17 receives direct asynchronous chunks and player-head profiles, and plain or unknown
Bukkit-compatible servers retain the shared fallback. Folia 1.19.4+ selects its direct scheduler
and player-head providers and never receives the Bukkit scheduler. Older
or incorrectly identified Folia builds fail platform selection. A custom fork does not receive unverified native behavior; it
needs a versioned provider and testable API contract first.

## Exception handling

- Do not use empty catch blocks.
- Do not catch `Throwable` unless performing top-level isolation or shutdown protection.
- Catch the narrowest useful exception and retain its cause.
- Logs include the component, operation, relevant safe identifiers, and corrective action.
- Credentials, connection strings, tokens, and private message contents are never logged.
- Repeated failures are rate-limited without hiding the first full diagnostic.

Returning an empty collection, zero, or `false` is permitted only when that value is the documented
semantic result. It must not hide an unsupported adapter or storage failure.

## Runtime isolation

Optional integrations receive independent lifecycle state. One failure must not leave its
listeners, tasks, commands, or subscriptions registered. Required integrations declare that
requirement in configuration and cause a controlled startup failure when unavailable.

Economy is optional. When Vault is absent, disabled, unsupported, has no registered economy
service, or fails initialization, AtlasFactions continues with a non-null disabled economy
adapter. Balance reads return zero and balance-changing operations fail closed while non-economy
faction gameplay remains available. The historical CoinEngine class remains only as a
dependency-free compatibility facade; economy implementations integrate through Vault.

Active-provider exceptions are isolated and logged once per operation. A transfer that withdraws
successfully but cannot deposit its destination immediately refunds the source. If that refund
also fails, AtlasFactions rejects the transfer and logs a severe data-integrity incident containing
the provider, accounts, amount, and both provider errors. It never reports that partial transfer
as successful.

CombatTagPlus is optional. Absence, disabled state, an unsupported major, or initialization failure
retains the non-null Bukkit fallback and reports players as not externally tagged. Once the direct
adapter is active, a failed combat-state lookup is protection-sensitive: the player is treated as
tagged, faction flight is denied, and the first failure is logged. Unknown active-provider state
must not grant a movement capability that the combat plugin may intend to block.

PlaceholderAPI is optional. Absence, disabled state, an unsupported major, failed provider
selection, or rejected expansion registration leaves a non-null fallback that preserves the input
text. Unrelated faction gameplay and startup continue. After successful activation, an exception
or linkage failure during replacement is logged once and returns the original text rather than a
partial value or an exception. AtlasFactions unregisters its owned expansion during shutdown; an
unregistration rejection is reported by lifecycle cleanup.

EssentialsX is optional. Absence, disabled state, versions before 2.18, an incompatible main
class, or initialization failure retains the non-null Bukkit fallback. Teleport ownership is
declined so Atlas commands can use their Bukkit path, vanish returns false when no provider is
active, and external home processing does not run. After activation, teleport and home failures
return safe failure results and are logged once per operation. A vanish lookup failure returns
true because revealing a player whose external visibility state is unknown is not safe. Failed
home inspection or deletion never removes Atlas tracking as if deletion succeeded.

Spawner plugins are optional and tried in the configured priority order. A missing, disabled,
unsupported, incompatible, or failed provider cannot prevent faction startup or a lower-priority
approved provider from being selected. If no provider activates, native Bukkit reports one spawner
per block. Active lookup exceptions, linkage failures, null inputs, and external counts below one
also produce one and log the first provider failure. AtlasStacker custom-event failures are
isolated from Bukkit's event dispatcher, and shutdown unregisters its listener before clearing the
selected adapter.

CoreProtect is optional. Absence, disabled state, unsupported plugin/API versions, incompatible
main classes, or initialization failure leave the block-history adapter unavailable and prevent
the faction inspect command from being registered. Unrelated faction gameplay continues. A
runtime lookup or linkage failure returns no history rows and logs once instead of throwing from
the player interaction listener.

PrinterMode is optional. Absence or provider failure leaves its external event listener
unregistered. Once active, a neutral Bukkit policy cancels printer enable while the faction has a
raider. A policy exception or linkage failure is protection-sensitive: the event is cancelled and
the first failure is logged. Shutdown always unregisters the adapter-owned listener.

WorldGuard is optional while both WorldGuard configuration switches are disabled. If claim-region
checking or WorldGuard build priority is enabled, WorldGuard becomes security critical: an absent,
disabled, unsupported, or failed adapter stops startup. Once active, a failed build query cannot
grant the WorldGuard-priority bypass, and a failed chunk-overlap query is treated as protected so
the claim is denied. The first failure for each operation is logged with its cause.

External permission plugins are optional metadata providers, not the authority for AtlasFactions
command nodes. LuckPerms 5 and Vault 1 may provide a primary group, while every access decision
still uses Bukkit's `CommandSender.hasPermission`. Missing, disabled, unsupported, or failed
providers therefore keep a non-null Bukkit adapter. Invalid permission input and Bukkit check
failures deny access; group lookup failures return no group and are logged once per operation.

## Storage safety

- The previous valid JSON file is preserved until the replacement is complete.
- A selected MySQL backend never silently falls back to JSON.
- Failed JSON serialization is reported before queueing. Rejected, failed, or timed-out ordered
  writes are reported while the replacement engine retains the prior valid live file.
- Redis synchronization failure does not invalidate committed authoritative data.
- Corrupt or unmigratable data is quarantined or restored from backup; it is not replaced by an
  empty dataset without explicit administrator action.

## Operational reporting

The startup report includes the selected distribution, adapter, detected Minecraft,
Java and NMS revision, and the state and implementation of every required and optional platform
capability. Required material, message, item-data, chunk, or scheduler failures stop startup and
trigger lifecycle rollback. Optional action-bar, equipment-packet, and colored-particle limitations
are logged and their work is not scheduled.

The administrator-only `/f health` report now includes:

```text
distribution and Minecraft version
selected storage backend and schema version
resolved platform capabilities
enabled and disabled integrations
degraded features and reasons
```

The report also includes lifecycle state, JSON writer intake and queue depth, scheduled task count,
managed executor queues, and in-memory faction/player counts. It contains no filesystem paths,
credentials, connection strings, or private configuration values. Optional absence is normal;
failed, unsupported, or unexpectedly uninitialized integrations produce a degraded report.

`factions.health` defaults to operators and belongs to `factions.kit.admin`; it is not part of the
default player kits. `/f version` remains the short player-facing command. If report construction
fails, the administrator receives a short error and the complete cause is retained in the server
log.
