# Wall and buffer checks

For checks alongside live raid timers, shields, rally points and alerts, open the [defense dashboard](coordination.md) with `/f defense`.

![The defense panel shows Rowan’s last wall check and 14 minutes left on the timer.](../assets/showcase/defense.png)

Open **Defense checks** in `/f menu` or run `/f check`. Each area shows its own countdown and last checker. Inspect the area before confirming. The plugin can verify where you are standing. It cannot tell whether you inspected the walls.

| Command | Bukkit permission | Action |
| --- | --- | --- |
| `/f check` | `factions.check` | Open the panel and receive reminders. |
| `/f check walls` | `factions.check.walls` | Confirm a wall check. |
| `/f check buffers` | `factions.check.buffers` | Confirm a buffer check. |
| `/f checks [player]` | `factions.checks` | Browse recent checks or filter by a current member's exact name. |
| `/f checks top` | `factions.checks.top` | Rank visible members by completed checks. |

The player kit includes all five nodes. Each command uses its own permission and a minimum faction role, which defaults to recruit. A panel button rechecks the destination's permission, faction, role and command restrictions when clicked. The confirmation runs on the player's next tick. The same deny rules apply to `/f` and `/factions`, including open menus and reminders.

## First check

1. Claim your base and mark it with [`/f setbaseregion`](base-regions-and-shields.md). Claim the surrounding land separately.
2. Inspect your walls. Stand in one of your faction's base chunks and run `/f check walls` or select **Walls** in the panel.
3. Inspect the buffer. Stand on your own land outside the base and run `/f check buffers`. By default, an owned base chunk must be within 10 chunks along both axes in the same world.

A successful check restarts that area's timer and begins a faction-wide cooldown. Another member cannot earn duplicate credit during the cooldown. Checking the other area remains available. Rejected attempts leave history and contribution totals unchanged.

## Timing and reminders

Wall checks are due every 15 minutes and buffer checks every 30 minutes by default. A timer starts when the area becomes eligible. Location checks require a configured base. During grace or an active shield, the default rules freeze both clocks and reject confirmations. When the pause ends, each countdown resumes where it left off.

Eligible online members receive one reminder five minutes before a check is due and one overdue notice. If a reload or pause interrupts the entire delivery, the next eligible poll retries the notice. An overdue timer stays overdue until someone confirms. A missed deadline does not award points, record a successful check or apply a penalty. Timers use real elapsed time, including server downtime for running clocks. Saved paused clocks stay frozen until the server observes that the pause has ended.

## History and rankings

The history lists the newest confirmations first, with timestamps in the configured activity time zone. The panel filters out former members and players hidden from the viewer. Alt visibility follows the [dashboard rules](faction-dashboard.md). A last checker who is no longer visible appears as **Unavailable**.

`/f checks top` starts with the combined number of tracked wall and buffer checks. Cycle through individual check types and name, or change the period between today, this week and the season. Ties use alphabetical order. `/f contributions` also shows both counts. The history limit does not cap rankings. A new season resets rankings and leaves recent history and operational timers intact.

## Configuration

Edit `factions.yml`, run `/f reload` and reopen any menus. The `wall-checks` and `buffer-checks` sections each accept the following settings.

| Key | Default | Effect |
| --- | --- | --- |
| `enabled` | true | Enable confirmations and reminders for this area. |
| `interval-minutes` | 15 walls, 30 buffers | Set the deadline from 1 to 10,080 minutes. |
| `reminder-minutes` | 5 | Lead time shorter than the interval. Zero disables early reminders. |
| `cooldown-seconds` | 60 | Minimum time between confirmations, from one second to the full interval. |
| `notify-overdue` | true | Send a notice when the deadline passes. |
| `require-location` | true | Require the location described above. Disabling it permits confirmation from anywhere. |
| `pause-during-grace` | true | Pause during global grace. |
| `pause-during-shield` | true | Pause during the faction's active shield. |

Only `buffer-checks` uses `radius-chunks` (1–1,000, default 10).

| Other setting | Effect |
| --- | --- |
| `commands.check` | Enable the panel, check submissions and reminders. |
| `commands.checks` | Enable history and its rankings subcommand. |
| `checks.rankings-enabled` | Toggle rankings separately. |
| `checks.role`, `checks.history-role`, `checks.rankings-role` | Set minimum roles for checking, browsing history and viewing rankings. |
| `checks.history-limit` | Retain 1–1,000 recent entries per faction, default 100. Reducing this limits the display immediately and trims stored history on the next confirmation. |
| `member-stats.check-tracking` | The default `auto` counts both check types with the original metrics list. With a custom list, choose `walls`, `buffers` or `both` to opt in. Use `none` to stop both counters. |
| `member-stats.enabled` | Disabling statistics hides rankings and stops credit. Timers and recent history continue to work. |

In `menus.yml`, use `dashboard.shortcuts.check` for the dashboard shortcut and `dashboard.checks` for the panel title, rows, items and slots. Set a button's `enabled` value to false to hide it. Area buttons accept `<state>`, `<player>`, `<elapsed>` and `<remaining>`.

Under `dashboard.stats`, edit the history and rankings titles, entries, empty state, labels and shared pagination controls. History entries accept `<player>`, `<type>`, `<timestamp>` and `<elapsed>`. Ranking entries support `<checks-total>`, `<wall-checks>`, `<buffer-checks>`, `<player>`, `<role>` and `<period>`. Command feedback and reminders use the `COMMAND.CHECK` and `COMMAND.CHECKS` message groups.
