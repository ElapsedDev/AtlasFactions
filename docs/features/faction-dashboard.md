# Faction dashboard

Open `/f menu` to see your faction's online count, points and available shortcuts. Select an icon to open the same menu as the corresponding faction command. Entering `/f` still opens help.

![Hovering over Faction perks in the dashboard shows where to review bonuses and available slots.](../assets/gameplay/faction-dashboard.png)

| Command | Bukkit permission | Default access |
| --- | --- | --- |
| `/f menu` | `factions.menu` | Faction members |
| [`/f tasks`](duties.md) | `factions.tasks` | Personal assignments. Managers can assign work and review submissions. |
| [`/f attendance`](duties.md) | `factions.attendance` | Personal results and event check-ins. Team standings require the reporting role and node. |
| [Player profile](recruitment.md) | `factions.profile` | Preview your own draft |
| Find players | `factions.lff` | View published player profiles |
| Recruitment | `factions.recruit` | Find recruiting factions |
| Applications | `factions.applications` | Personal history or the recruiter inbox for eligible managers |
| [`/f levels`](faction-progression.md) | `factions.levels` | Recruit and above when enabled |
| [`/f achievements`](faction-progression.md) | `factions.achievements` | Recruit and above when enabled |
| [`/f perks`](faction-progression.md) | `factions.perks` | Recruit and above when enabled. Changes also require `factions.perks.manage` and the management role. |
| [`/f quests`](faction-progression.md) | `factions.quests` | Recruit and above when enabled |
| [`/f raids`](raid-timers-and-grace.md#raid-reports) | `factions.raids` | Recruit and above, excluding alts by default |
| [`/f top menu`](faction-top.md#historical-standings) | `factions.top` | Players with ranking access |
| [`/f defense`](coordination.md) | `factions.defense` | Recruit and above |
| `/f activity`, `/f playtime` | `factions.activity` | Recruit and above |
| `/f contributions` | `factions.contributions` | Moderator and above |

The player kit includes these permissions. Each destination checks its own requirements. For example, a member denied the faction vault action cannot open the vault from the dashboard. Shortcuts also respect territory and permanent faction command restrictions for both `/f` and `/factions`. The menu hides restricted destinations and checks them again when opening them. The standard operator and administrative bypass rules apply.

The **Back** button on Raid reports and Faction Top follows the same rules. If your server blocks `/f menu` in enemy territory, opening either competition view there gives you no shortcut back to the dashboard. Atlas checks again when the click takes effect, including when you cross a claim boundary.

## Comparing members

The bottom row lets you change the period, cycle through sort options, move between pages and return to the dashboard. Higher values come first, with ties ordered by name. Activity opens on playtime and contributions on money deposited when those metrics are enabled. Selecting **Name** sorts alphabetically.

| View | What counts |
| --- | --- |
| Activity | Current online status or elapsed time since last seen, time connected as a member, player kills and deaths from all causes. |
| Money, TNT and XP | Successful member deposits and withdrawals, shown separately. A partial TNT withdrawal counts only the items delivered. Staff balance adjustments are excluded. |
| Spawners | Successful spawner block placements in the member's own claims, excluding admin bypass. Removing a spawner leaves the placement count intact. |
| Mission progress | Units credited toward active missions. If three units remain and a player contributes ten, they receive credit for three. |
| Raid hits | Accepted hits that start or refresh a raid in the target base, attributed to a player from the attacking faction. An explosion attributed only to land ownership gives no individual credit. |
| Wall and buffer checks | [Successful checks](defense-checks.md) count separately. Use `/f checks top` to compare combined or individual check counts. |

![Rowan’s weekly contributions include 64 TNT, 120 XP and twelve wall checks.](../assets/gameplay/contributions.png)

Each faction keeps its own totals. Only current members appear. Rejoining the same faction resumes its totals for the current period. A hidden online player is omitted from a viewer's list. The plugin starts counting when tracking is enabled. Existing server statistics and old audit entries are excluded.

## Server settings

Edit `factions.yml` and run `/f reload`. Reopen the menu after a reload.

| Setting | Effect |
| --- | --- |
| `commands.menu`, `commands.activity`, `commands.contributions` | Enable each command independently. The activity switch also controls its playtime alias. Disabling a command leaves collection enabled. |
| `member-stats.enabled` | Pause or resume collection and both statistics views. Previously saved totals are retained. |
| `member-stats.activity-role`, `member-stats.contributions-role` | Minimum faction role. Choose `recruit`, `normal`, `moderator`, `coleader` or `leader`. |
| `member-stats.include-alts` | Defaults to false. When enabled, showing alt entries also requires the alt command and access to `/f alt list`. |
| `member-stats.metrics` | Remove a metric from the bundled list to stop collecting and ranking it. Its placeholder displays the disabled label. |
| `member-stats.check-tracking` | Choose `both`, `walls`, `buffers` or `none`. The default `auto` tracks both checks only with the original metrics list. |
| `member-stats.time-zone` | Calendar time zone, default `UTC`. Days start at local midnight and weeks start on Monday. |
| `member-stats.default-period` | Start on `daily`, `weekly` (default) or `season`. |
| `member-stats.season` | Set a unique ID for each new map or season. Changing the ID starts fresh totals across all three periods as each member is updated. Back up your data first if you need past results. |

In `menus.yml`, edit `dashboard` for titles, row counts, shortcut slots, icons and lore. Use `enabled: false` to hide individual shortcuts or footer buttons. Shortcut IDs are fixed. Slots start at zero. The statistics footer uses slots 0 through 8 relative to the last row. Set `dashboard.stats.player-heads` to false to use the configured entry materials.

Use `<faction>`, `<members>`, `<online>` and `<points>` in shortcuts. Entries support `<player>`, `<role>`, `<period>` and the metrics for that view, such as `<playtime>` or `<tnt-in>`. Activity also supports `<status>`. Edit `dashboard.stats.labels` to translate the period, status and ranking labels. Footer buttons accept `<period>`, `<sort>`, `<page>` and `<pages>`.
