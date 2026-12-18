# Faction levels and quests

Set `progression.enabled` to `true` in `factions.yml` and run `/f reload`. The bundled settings enable both views. Members can open them from [the dashboard](faction-dashboard.md) or use the commands directly.

| Command | Permission | Minimum role setting |
| --- | --- | --- |
| `/f levels`, `/f level` | `factions.levels` | `level-role` |
| `/f quests`, `/f quest` | `factions.quests` | `quest-role` |

Both roles default to recruit. The player permission kit includes both nodes. Change the shortcut slots, icons, lore, titles and labels in `menus.yml` under `dashboard.shortcuts` and `dashboard.stats`. Set `announcements` to `false` in the progression settings to silence faction reward messages.

## Earning XP together

Levels start at zero. The `levels` list gives each tier a name, cumulative XP threshold and point award. Keep thresholds in increasing order. Crossing several levels in one action pays each new tier once. Direct XP belongs to the contributing member and counts toward the faction total. Quest and streak XP count only toward the faction total.

For example, three eligible wall checks earn 15 direct XP. The default **Wall watch** quest adds 25 team XP and two [faction points](faction-points.md). Each member sees their own share of the three checks. A fourth eligible check still earns direct XP.

Each row in `sources` sets XP per unit, the maximum units per member per day and a cooldown in seconds. A zero cooldown allows consecutive actions. The limits apply to both XP and quest credit, independently of member statistics. An action that can neither earn XP nor advance an unlocked quest leaves the limits and season unchanged.

| Source | Accepted action |
| --- | --- |
| `wall-checks`, `buffer-checks` | A successful [defense check](defense-checks.md) |
| `missions` | Units accepted by the active [mission](faction-missions.md), up to its remaining target |
| `mission-completions` | Completing the active mission |
| `fish` | A successful fishing catch |
| `enemy-kills` | Defeating a non-alt member of another faction with an enemy relation |
| `raid-hits` | A qualifying raid hit attributed to a member of the raiding faction |
| `spawners` | Placing a spawner on faction land. Add this source explicitly if your server allows repeat placements to count. |

Members using admin bypass earn nothing. Alts are excluded unless `include-alts` is enabled. The enemy cooldown also applies across the entire attacking faction for the same victim. Set `repeat-victim-seconds` to zero to disable that extra check.

## Objectives and resets

Every unlocked quest runs automatically alongside `/f mission`. A quest requires a unique ID, display name, period, configured source, target, minimum level and both reward amounts. Add a row like this under `progression.quests`.

```yaml
# factions.yml > progression.quests
- id: weekly-watch
  name: Weekly watch
  period: weekly
  source: wall-checks
  target: 20
  minimum-level: 1
  xp: 75
  points: 5
```

An action that unlocks a quest earns no credit toward that quest. The next qualifying action counts. Each quest pays once per faction per period. Daily quests reset at local midnight and weekly quests on Monday in `time-zone` (default `UTC`). Completing consecutive periods adds `streak-bonus-xp` per extra completion, up to `streak-bonus-limit` steps. Missing a period breaks the streak. Cooldowns continue across midnight.

- The first contribution fixes the target and rewards for that faction until reset. Editing them keeps active and completed quests consistent across reloads and restarts. Use a new ID for a different source or period. A new ID starts with no progress.
- Set `quests-enabled` or `levels-enabled` to `false` to run either feature alone. With levels disabled, XP pauses and only level-zero quests and shop offers are available.
- Add `minimum-level` to individual [shop offers](faction-shop.md) to gate purchases. Existing offers require level zero.
- Back up faction data before changing `season`. Members see fresh totals immediately. The first accepted contribution replaces that faction's old season, including limits and streaks. Existing faction points remain available.

## Integrations

[AtlasGateway](../gateway.md) can share progression with linked clients and send completion events. Set `progression.gateway` to `false` to keep progression in game.

PlaceholderAPI supports `%factionsuuid_faction_level%`, `%factionsuuid_faction_xp%`, `%factionsuuid_faction_xp_remaining%`, `%factionsuuid_player_faction_xp%`, `%factionsuuid_faction_quests_completed%` and `%factionsuuid_faction_quests_total%`. Remaining XP is zero at the highest level. Quest counts cover the current daily and weekly periods.
