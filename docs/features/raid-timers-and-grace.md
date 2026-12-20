# Raid timers and grace

Raid timers track the attacking faction and the defending base. Cooldowns and configured phases control what happens during and after a raid.

| Command | What it does |
| --- | --- |
| `/f raids` | Open active encounters and recent reports for your faction. |
| `/f raids history` | Review completed raids. |
| `/f raids stats` | Count attacks, defenses, confirmed breaches and PvP results in the retained reports. |
| `/f rcontrol breach <defender>` | Staff can confirm a breach once during a live raid. |
| `/f raid` | See the raid your faction is leading. Staff in admin bypass see all active raids. |
| `/f raidinfo <faction>` | Look up the attacker, target and remaining raid grace for a faction. |
| `/f raidcontrol` | Open the staff raid-control panel. |
| `/f grace`, `/f sotw`, `/f lockspawners` | Staff toggles for server-wide grace, start-of-the-world mode, and spawner locking. |

![The staff panel identifies Grove as the attacker and Ember as the defender in phase three.](../assets/gameplay/raid-timers-and-grace.png)

Use `raidtimer-settings` in `menus.yml` for phases and cooldowns. Set `raidtimer-settings.enabled` to false to stop new timers and renewals. If a raid has 12 minutes left when you turn timers off, the same attacker and defender stay paired for those 12 minutes. Server-wide grace also affects roster changes and recruitment.

## Raid reports

Open **Raid reports** in `/f menu` or run `/f raids`. The list includes raids you started and attacks against you. Select a report to see hits, kills and deaths for visible participants still on your team. Alt visibility follows the [dashboard rules](faction-dashboard.md). Select **Timeline** to see the recorded milestones in chronological order, with the time since the first hit. A plus sign means the participant list reached its limit. The aggregate counters keep running.

The timer can refresh many times. The report keeps the original start, duration, latest hit and kill, confirmed breach time and end. Each accepted TNT hit inside the defending base counts once. A direct player source on the attacking team earns personal credit. A land-only source can establish a faction hit without identifying the player. Shots that miss, cancelled explosions and third-party fights earn no credit. PvP counts only opposing members when the victim dies inside the defender's claimed base during the paired timer.

**Example.** Sky hits River's base 60 times. The default result is **Heavy pressure**. If staff verify a breach in game, they run `/f rcontrol breach River` before the timer ends. Both factions then see **Confirmed breach**. Other finished raids show **No confirmed breach**. Only staff with the existing `factions.bypass` access can confirm. Confirmation never changes the timer, awards points or declares a winner.

The opening value uses the existing verified valuation. The closing value uses the last verified scan of the defender completed after the raid started and by the time it ended. An unavailable endpoint leaves the change blank. A change can reflect other activity, including spawner maturation. It cannot prove damage, loot or a breach.

### Report settings

In `factions.yml`, use [the report switches](../feature-toggles.md#raids-and-competition) and these limits under `raid-reports`.

| Key | Default | What it controls |
| --- | --- | --- |
| `role` | `recruit` | Minimum role in addition to `factions.raids`. |
| `history-limit` | 25 | Completed reports retained per faction, 1 to 100. |
| `participants-limit` | 100 | Distinct credited players per raid, 1 to 250. |
| `pressure-hits` | 50 | Minimum accepted hits for Heavy pressure. Zero turns off this classification. |

Reports start with new timers. With reports off, Atlas keeps past results and stops recording hits, kills and confirmations. Raids ending while disabled do not produce a report. Disabling new timers leaves saved reports available. The [original audit log](faction-logs-and-inspection.md#raid-history) remains separate. See [AtlasGateway](../gateway.md#http-api) to share summaries.

Atlas saves both factions' timer links and reports together. If a raid ends during an autosave, the saved state reflects the same moment for both sides. An incomplete report triggers [JSON recovery](../storage.md#save-process). Keep the live file and its backup together when moving a server.

## Reading a raid timer

An attacker can have one active target. When two regions try to start a raid for the same attacker at once, the first accepted target keeps the timer. Ending that timer releases the attacker for a new raid.

Each key in `raidtimer-settings.phases` is an inclusive upper limit in minutes remaining. The largest key sets the duration. The command, reminders and staff panel use the same clock.

| Remaining time with bundled settings | Display |
| --- | --- |
| Over 15 minutes through 30 minutes | Phase 3 |
| Over 5 minutes through 15 minutes | Phase 2 |
| Over zero through 5 minutes | Phase 1 |
| Zero | Timer ends and raid grace begins |

While timers are enabled, a qualifying hit from the same attacker inside the defending base refreshes the countdown. The original opening valuation stays fixed. Reloading settings applies the new thresholds to elapsed time. Removing all positive phases prevents new timers and ends active ones on the next timer check.

Both factions can review the result in [raid history](faction-logs-and-inspection.md).
Cancelled explosions cannot start or refresh a timer. A cancelled disband leaves the raid active.
When a faction disbands, the surviving side keeps its raid entry.

An explicit phase list replaces the bundled thresholds. For a 12-minute raid with a
three-minute final phase, set the following in `menus.yml`. Keep any restrictions your
server requires on each phase. Atlas skips malformed and nonpositive thresholds.

```yaml
# menus.yml
raidtimer-settings:
  phases:
    12:
      phase-name: "Opening"
      restrictions: [GENBUCKETS, PRINTING]
    3:
      phase-name: "Final"
      restrictions: [GENBUCKETS]
```
