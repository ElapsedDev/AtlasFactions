# Optional integrations

Standalone factions and JSON storage work without optional plugins. Use the administrator command `/f health` to see the providers selected on a running server.

| Integration | Build profile | Purpose |
| --- | --- | --- |
| Vault permissions, LuckPerms 5 | Default | Permission and metadata integration |
| Vault economy | Default | Balance and transfer operations using a registered economy provider |
| PlaceholderAPI 2 | Default | Faction placeholders |
| EssentialsX 2.18+ (2.x) | Default | Teleports, vanish checks and home protection |
| WorldGuard 7 | Default | Region policy |
| WorldGuard 6 | Additional APIs | Legacy region policy |
| CombatTagPlus 1 | Additional APIs | Combat-tag checks |
| CoreProtect API 5+ | Additional APIs | Block-history inspection |
| PrinterMode 1 | Additional APIs | Printer events and policy |
| AtlasStacker, AdvancedSpawners, FactionsKore | Additional APIs | Spawner events or stacked-spawner counts |

Service descriptors register Atlas adapters. Install each external plugin separately and check its server-version compatibility. If a dependency is installed and the matching Atlas adapter was omitted at build time, its hook can report unsupported or degraded. [Build profiles](dependencies.md) · [Failure handling](failure-policy.md)

## EssentialsX

Both Legacy and Modern include the adapter. Install EssentialsX separately and restart. With EssentialsX 2.22.0 running, look for `essentials: ACTIVE` and `adapter=essentialsx-v2` in the Atlas startup log. An older b198 JAR can lack the adapter even though its version string is identical. See [troubleshooting](troubleshooting.md#essentialsx-adapter-warning).

Without a working provider, Atlas keeps Bukkit teleport and visibility behavior. To keep Atlas warmups with EssentialsX installed, stop the server and set the existing `homesTeleportCommandEssentialsIntegration` field to `false` in `plugins/Factions/conf.json`. In versioned files the field is inside `data`. This affects `/f home`, `/f wild` and `/f stuck`.

**Before upgrading**, review `anti-sethome.enabled` in `factions.yml`. With the adapter active, home protection can remove expired EssentialsX homes on another faction's land. This check is independent of the teleport switch.

Atlas checks online players' homes every 30 seconds. The default grace period is 90 seconds
(`anti-sethome.expiration: 90000` in milliseconds). Before removing a home, Atlas rechecks
the owner, name, location and current claim. Logging out keeps the original deadline.
If the owner returns after it expires, the next scan can remove the unchanged home.
Moving the home or removing it for an online scan starts a new grace period on the next
detection. After a restart, Atlas gives the home a fresh grace period because the saved
name and timestamp cannot prove its location. Failed removals are retried.

Atlas checks personal `/back` requests when Bukkit resolves the command to EssentialsX.
This includes its registered aliases `/eback`, `/return` and `/ereturn`, plus namespaced
forms such as `/essentials:back`. If another plugin owns `/back`, that plugin handles it.

Players with `essentials.back.others` still follow the personal return rules when they
name themselves. For example, if Bob runs `/back Bob`, Atlas checks Bob's return point.
If Bob runs `/back Alice`, Atlas leaves Alice's teleport to EssentialsX. For partial names,
the EssentialsX warmup identifies who will move.

Atlas checks the destination at command time, after warmup and at landing. If a block is
obstructed, EssentialsX may choose a safe spot across a claim boundary. Atlas cancels the
teleport if that spot belongs to another faction. The same check applies if the claim changes
while the chunk loads. Cancelling a nearby warp leaves the pending return protected.
If a later return lands where that warp was cancelled, Atlas checks the claim again.

Bukkit does not identify which command caused a landing. For up to 30 seconds after
warmup, Atlas compares the landing position and facing with pending EssentialsX requests.
An exact match to a pending warp takes priority. If a safe landing could belong
to either a relocated warp or a pending `/back`, Atlas keeps checking both arrivals, even
when the warp lands on the saved return point. This can also cancel an ambiguous warp
into another faction's claim.

For visibility checks, a player counts as
vanished if EssentialsX reports vanish or a plugin sets `vanished` metadata to true.
An entry set to false after leaving vanish does not hide the player.
