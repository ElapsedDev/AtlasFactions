<a id="faction-levels-and-quests"></a>

# Faction progression

Set `progression.enabled` to `true` in `factions.yml` and run `/f reload`. The bundled settings enable levels and quests. [Achievements and perks have separate switches](../feature-toggles.md#progression-and-rewards), both off by default. Members can use [the dashboard](faction-dashboard.md) or the commands below.

| Command | Permission | Minimum role setting |
| --- | --- | --- |
| `/f levels`, `/f level` | `factions.levels` | `level-role` |
| `/f quests`, `/f quest` | `factions.quests` | `quest-role` |
| `/f achievements`, `/f achievement` | `factions.achievements` | `achievements.role` |
| `/f perks`, `/f perk` | `factions.perks` | `perks.role` |

Viewing defaults to recruit. Activating and resetting perks also require `factions.perks.manage` and `perks.manage-role` (leader by default). The player permission kit includes all five nodes. Change the shortcut slots, icons, lore, titles and labels in `menus.yml` under `dashboard.shortcuts` and `dashboard.stats`. Set `announcements` to `false` in the progression settings to silence faction reward messages.

## Earning XP together

Levels start at zero. The `levels` list gives each tier a name, cumulative XP threshold and point award. Keep thresholds in increasing order. Crossing several levels in one action pays each new tier once. Direct XP belongs to the contributing member and counts toward the faction total. Quest, streak and achievement XP count only toward the faction total.

For example, three eligible wall checks earn 15 direct XP. The default **Wall watch** quest adds 25 team XP and two [faction points](faction-points.md). Each member sees their own share of the three checks. A fourth eligible check still earns direct XP.

Each row in `sources` sets XP per unit, the maximum units per member per day and a cooldown in seconds. A zero cooldown allows consecutive actions. The limits apply to XP, quest and achievement credit, independently of member statistics. An action that can neither earn XP nor count toward a quest or achievement leaves the limits and season unchanged.

| Source | Accepted action |
| --- | --- |
| `wall-checks`, `buffer-checks` | A successful [defense check](defense-checks.md) |
| `missions` | Units accepted by the active [mission](faction-missions.md), up to its remaining target |
| `tasks` | An approved or automatically completed [duty](duties.md#optional-rewards-and-sharing). Enable `duties.rewards` and add this source explicitly. Event check-ins earn no XP. |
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

An action that unlocks a quest earns no credit toward that quest. The next qualifying action counts. For example, if a mission completion also finishes a duty and the combined XP reaches level 1, the **Mission crew** quest unlocks with zero progress. Each quest pays once per faction per period. Daily quests reset at local midnight and weekly quests on Monday in `time-zone` (default `UTC`). Completing consecutive periods adds `streak-bonus-xp` per extra completion, up to `streak-bonus-limit` steps. Missing a period breaks the streak. Cooldowns continue across midnight.

- The first contribution fixes the target and rewards for that faction until reset. Editing them keeps active and completed quests consistent across reloads and restarts. Use a new ID for a different source or period. A new ID starts with no progress.
- Set `quests-enabled` or `levels-enabled` to `false` to run either feature alone. With levels disabled, XP pauses and only level-zero quests and shop offers are available.
- Add `minimum-level` to individual [shop offers](faction-shop.md) to gate purchases. Existing offers require level zero.
- Back up faction data before changing `season`. Members see fresh totals immediately. The first accepted contribution, qualifying ranking update or successful perk change starts the new season. It clears limits, streaks, seasonal achievements, selected perks and the change timer. Existing points and permanent achievements carry over.

## Achievements

Set `progression.achievements.enabled` to `true`. Use `/f achievements progress` to find unfinished goals and `/f achievements completed` to review earned honors. Each tier is a separate entry. For example, the first ten eligible wall checks earn Bronze and also count toward Silver at fifty. The same ten checks count toward Legendary even if they span multiple seasons, because that tier has `permanent: true`.

![Sentinels Bronze is complete with ten wall checks from Rowan, earning 20 XP and two points.](../assets/gameplay/achievements.png)

Each entry needs a unique `id`, `name`, `tier`, `source`, `target`, `xp` and `points`. Keep IDs stable. The first credit fixes the source, target, permanence and numeric rewards. Use a new ID for a different objective. Reaching the target pays once, subject to the faction point cap. With levels disabled, completions grant zero XP.

For example, add this row to the existing list to reward the faction's first 25 eligible catches of the season. Keep `fish` in `progression.sources`.

```yaml
# factions.yml > progression.achievements.entries
- id: angler
  name: Harbor Crew
  tier: Bronze
  source: fish
  target: 25
  xp: 20
  points: 2
  badge: Angler
```

| Source | How it counts |
| --- | --- |
| A configured action from the table above | Accepted units after cooldowns and limits. The menu shows each viewer's contribution. |
| `contributors` | Different members who contributed an accepted action. Each counts once. A repeat action uses no allowance unless it also earns XP or advances another goal. |
| `quests` | Completed daily and weekly objectives, credited to the member who finished them. |
| `quest-streak` | Highest streak achieved on a single quest. |
| `level` | Highest level reached on a progression update, including XP from other achievements. |
| `top-minutes` | Best continuous run as the sole verified, positive [Faction Top](faction-top.md) leader, measured between complete scans. |

The last three are faction records with no personal count. A tie, incomplete scan, change of leader, reload, restart or gap over `top-max-gap-seconds` breaks the current run. Keep the gap longer than your scan interval. The default allows 45 minutes between scans.

- `hidden: true` hides an entry until completion. Optional `title` and `badge` text appears on `/f show` after completion. Set `achievements.showcase: false` to keep honors off that public view.
- Optional `commands` is a list of up to ten trusted console commands without leading slashes. Use `<faction-id>` for the numeric ID and `<player>` for the completing member. Ranking awards have no player, including levels they unlock. Use faction-only commands for these rewards.
- A rejected dispatch or thrown exception stops the batch. A registered command can print usage or return `false` while Bukkit reports a successful dispatch. Later commands can still run. AtlasFactions does not retry the batch or reverse native rewards. Check the receiving plugin's records before compensating players. External commands run separately from JSON saves.

## Perks

Set `progression.perks.enabled` to `true`. Open `/f perks` to check slots and requirements. Use `/f perks active` to list selected effects. **View only** means you cannot manage perks. Eligible leaders can click an available choice or run `/f perks activate watchtower`. For unlocked choices, the menu flags raid locks, cooldowns, full slots, duplicate effects and command restrictions. The server rechecks access when you click.

![At level one, Watchtower offers a 20 percent check XP bonus and Ember has one free slot.](../assets/gameplay/perks.png)

Use `/f perks reset` to clear **all** selections. Each successful change, including reset, starts the faction-wide `change-cooldown-seconds` timer (one day by default, zero to disable). Set `raid-lock` to block changes for both sides during raids. Alts and members in admin bypass cannot manage perks.

In this [staged raid](../showcase.md#under-attack), Ember already has Watchtower active. Hovering over Siege shows the time until the next change and the raid lock.

![The Siege tooltip shows the remaining cooldown and explains that perks cannot change during a raid.](../assets/gameplay/perk-raid-lock.png)

The bundled `slots: [0, 1, 2, 3, 3]` gives one slot at Outpost, two at Stronghold and three from Citadel onward. Higher levels reuse the last entry. Each perk needs a unique `id`, `name`, `category`, `minimum-level`, `effect` and `bonus`. An optional `achievement` references a required achievement ID. Missing or disabled prerequisites keep the perk locked. Only one perk per effect can be active. After a reload, eligible selections take priority in activation order up to the current slot limit.

To give Harbor Crew a matching perk, add this entry. Once the faction earns Harbor Crew, reaches level one and has a free slot, its leader can run `/f perks activate harbor`. With the default daily fishing limit, each member can then earn credit for 30 catches instead of 25. The same percentage applies to the other sources.

```yaml
# factions.yml > progression.perks.entries
- id: harbor
  name: Harbor Pass
  category: Gathering
  minimum-level: 1
  achievement: angler
  effect: daily-limit
  bonus: 20
```

### Effects

| Effect | What the bonus changes |
| --- | --- |
| `check-xp`, `raid-xp` | Increases XP per wall or buffer check, or per raid hit. |
| `quest-xp` | Increases quest XP including streak bonuses when the first unit is credited. Active quests retain their original payout. |
| `daily-limit` | Raises per-member source limits up to one million units. Cooldowns still apply. |
| `shop-discount` | Reduces point prices by up to 90%. Reopen an offer if its price changes. |
| `warps` | Adds 1–10 destinations to the purchased warp limit. If the bonus expires, you can still visit or delete [saved warps](homes-and-warps.md). |
| `travel` | Reduces [home and warp warmups](homes-and-warps.md#warmups-and-fees) managed by AtlasFactions. EssentialsX controls its own home teleports. |

Percentages range from 1 to 100 unless otherwise specified. Increases round to the nearest unit. Discounts and seconds saved round down. For example, a 10% discount on a 13-point offer saves one point.

### Configuration limits

Use 1–100 entries in each enabled list. IDs are case-sensitive and accept 1–48 letters from `A–Z` or `a–z`, digits, underscores and hyphens. Use whole numbers for targets, bonuses, rewards and timers.

| Setting | Allowed values |
| --- | --- |
| Achievement `target`, `xp`, `points` | Target 1–10,000,000, XP 0–10,000,000 and points 0–1,000,000 |
| `achievements.top-max-gap-seconds` | 1–86,400 seconds |
| `perks.slots` | 1–101 entries, each granting 0–7 slots |
| Perk `minimum-level` | 0–100. With levels disabled, only level zero is available. |
| `perks.change-cooldown-seconds` | 0–2,592,000 seconds (30 days) |

## Integrations

[AtlasGateway](../gateway.md) can share progression with linked clients and send completion events. Set `progression.gateway` to `false` to keep progression in game.

PlaceholderAPI supports `%factionsuuid_faction_level%`, `%factionsuuid_faction_xp%`, `%factionsuuid_faction_xp_remaining%`, `%factionsuuid_player_faction_xp%`, `%factionsuuid_faction_quests_completed%` and `%factionsuuid_faction_quests_total%`. See the [placeholder list](../placeholders.md) for achievement and perk counts. Remaining XP is zero at the highest level. Quest counts cover the current daily and weekly periods.
