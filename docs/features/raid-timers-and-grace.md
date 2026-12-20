# Raid timers and grace

Raid timers track the attacking faction and the defending base. Cooldowns and configured phases control what happens during and after a raid.

| Command | What it does |
| --- | --- |
| `/f raid` | See the raid your faction is leading. Staff in admin bypass see all active raids. |
| `/f raidinfo <faction>` | Look up the attacker, target and remaining raid grace for a faction. |
| `/f raidcontrol` | Open the staff raid-control panel. |
| `/f grace`, `/f sotw`, `/f lockspawners` | Staff toggles for server-wide grace, start-of-the-world mode, and spawner locking. |

![The staff panel identifies Grove as the attacker and Ember as the defender in phase three.](../assets/gameplay/raid-timers-and-grace.png)

Use `raidtimer-settings` in `menus.yml` for phases and cooldowns. Set `raidtimer-settings.enabled` to false to stop new timers and renewals. If a raid has 12 minutes left when you turn timers off, the same attacker and defender stay paired for those 12 minutes. Server-wide grace also affects roster changes and recruitment.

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
