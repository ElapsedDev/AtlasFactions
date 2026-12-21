# Duties and attendance

Use **Duties** in [the faction menu](faction-dashboard.md) to see what needs doing and **Attendance** to check in or review the week. Both boards are for regular faction members. Each assignment has a faction-local number. Use the number on your card wherever the examples use `12`.

## Run a wall shift

1. An officer runs `/f tasks group east Alex Sam`. The order determines who goes first.
2. Run `/f tasks rotate @east walls 15 4`. This creates four consecutive 15-minute shifts. Alex takes the first and third, Sam the second and fourth.
3. During your window, run `/f check walls` at the correct location. A successful [defense check](defense-checks.md) completes that shift. A paused check, a cooldown response or a check outside the window earns nothing. The acceptance time decides which shift gets credit, even if processing finishes after the deadline.
4. Open `/f tasks team` to see active work. Use `/f attendance groups` for the weekly standings.

A rotation ends after its last shift. Editing a group affects future assignments. Players keep work already assigned to them. Leaving the faction or becoming an alt clears unfinished work and group membership.

![The defense panel shows the last successful wall check and the next deadline.](../assets/showcase/defense.png)

The defense panel above shows the faction's check timer. Your individual shift has its own start and deadline in `/f tasks`.

## Assign and review work

| Command | What happens |
| --- | --- |
| `/f tasks` or `/f tasks mine` | View open, scheduled and submitted work. High priority appears first, then the earliest deadline. |
| `/f tasks history` | Review your completed and missed assignments, newest first. |
| `/f tasks team` | View all current assignments and review submissions. |
| `/f tasks assign Alex 30 high Repair west wall` | Give Alex 30 minutes to finish a manual job. |
| `/f tasks submit 12` | Submit your own work before the deadline. You can also click its card. |
| `/f tasks approve 12` | Approve another member's submission. Officers can also click it on the team board. |
| `/f tasks return 12` | Return work for another attempt. After its deadline it becomes missed. |
| `/f tasks cancel 12` | Remove an unfinished assignment. Completed or missed entries stay in history. |
| `/f tasks groups` | List named rosters. Use `/f tasks group east -` to delete the group. |
| `/f tasks help` | Show command syntax. |

Use an exact name for one member, `@east` for a group or `*` for every regular member. The `all` shortcut works unless a member is named `All` in any combination of upper and lower case. In that case, `assign`, `track` and `event` stop and ask you to choose. Use `/f tasks assign player:All 30 high Repair west wall` for that member alone. In a group roster, `All` always means the player.

Group names use 1–16 letters, digits, underscores or hyphens, starting with a letter or digit. Choose `high`, `normal` or `low` priority and a short plain title of up to 64 characters. Group and faction assignments create a separate record for each player. A batch that exceeds the board limits creates no new records.

Submitted work stays available for review after the deadline. An officer cannot approve their own submission. The first valid decision wins even when two officers have the same card open. If the server clock moves backwards past the submission time, approval pauses. Retry the same number once the clock catches up. The submission stays pending and earns no credit until approved.

### Automatic progress

Use `/f tasks track Alex buffers 2 60 normal Outer patrol` for two buffer checks in 60 minutes. Replace `buffers` with `walls` or `missions` to track another source. For example, `/f tasks track @east missions 20 90 high Gather supplies` counts 20 units accepted by [faction missions](faction-missions.md) per player.

Only one matching open duty gets credit per action. Priority, then deadline, then assignment number break ties. Excess progress does not carry over. Existing location, cooldown and mission rules apply. A rotation supports only `walls` or `buffers` and requires a named group.

A mission contribution counts at the time the mission accepts it. For example, a final unit accepted just before the deadline still completes your duty if the notification arrives later. The [faction save](../storage.md#duties-and-attendance) keeps mission and duty progress together.

## Check in and review the week

Use `/f tasks event * 10 5 Base inspection` to open check-in in ten minutes and keep it open for five. Set the delay to zero for an immediate start. Each invited player clicks their event in `/f attendance` or runs `/f attendance checkin 12`. This records a personal check-in during the window. It does not verify location or time spent at the event. The start is inclusive and the deadline is exclusive.

| Command | What you see |
| --- | --- |
| `/f attendance` or `/f attendance mine` | Your weekly totals and upcoming or open events. |
| `/f attendance history` | Your past check-ins and absences. |
| `/f attendance team` | Current members ranked by completed duties plus attended events. |
| `/f attendance groups` | Groups ranked by the same score for work assigned through each group. Individual and whole-faction assignments do not count toward a named group. |

Weeks start Monday at midnight in `member-stats.time-zone` (UTC by default). Completion rate is completed duties divided by completed plus missed duties, rounded down to a whole percent. It shows zero until a result is recorded. A completion counts in the week it was approved or finished. A miss counts in the week of its deadline. Attendance and absence are separate. Open, scheduled and review counts reflect the current board, including active events.

## Permissions

| Access | Required nodes | Default minimum rank |
| --- | --- | --- |
| Personal duties | `factions.tasks` | Recruit |
| Assign, manage groups and review | `factions.tasks` and `factions.tasks.manage` | Moderator |
| Personal attendance and check-in | `factions.attendance` | Recruit |
| Team and group results | `factions.attendance` and `factions.attendance.team` | Moderator |

The player kit includes these nodes. The role checks still apply. A reviewer can manage assignments without access to team statistics and vice versa.

## Server settings

Open `factions.yml` and edit the existing `duties` section. See [feature toggles](../feature-toggles.md) for every switch. `enabled`, `attendance`, `groups`, `events`, `tracking` and `rotations` default to true. Turning a feature off preserves saved records. Deadlines continue to run, so cancel affected work before turning off tracking or check-ins for a long period.

| Setting | Default | Meaning |
| --- | --- | --- |
| `manage-role`, `report-role` | `moderator` | Minimum ranks for task management and team reports. |
| `reminder-minutes` | 10 | Interval for online members with open duties. Use 0 to disable or 1–1440 minutes. |
| `inactive-days` | 0 | Off by default. Set 1–365 days to flag offline members based on their last recorded login time and send a daily count to online reviewers with team report access. |
| `max-entries` | 1024 | Per-faction limit including retained history. Range 1–4096. |
| `history-days` | 28 | Prune older closed entries on assignment. Range 7–90 days. Pending reviews remain. |
| `max-shifts` | 48 | Maximum shifts in one rotation. Range 1–168. |
| `max-minutes` | 10080 | Maximum time to the last deadline, including delay and all shifts. Range 1–43200 minutes. |

The server checks for inactivity once a minute. If nobody is inactive or no eligible reviewer is online, it tries again the next minute. Once a reviewer receives the notice, other eligible reviewers in that round can still receive it. The first delivery starts a 24-hour wait for the faction. The next faction save preserves that deadline across restarts, even for a faction with no assignments.

A faction can save up to 32 groups and target up to 256 members per batch. Tracked goals range from 1 to 100000 units. Customize cards, labels and buttons in [menus.yml](../menus.md) under `dashboard.duties` and messages under `DUTY` in `messages.yml`.

### Optional rewards and sharing

- `duties.rewards` defaults to false. Enable it and add `tasks` to `member-stats.metrics` to count completions in contributions. If you customize that list and want both check metrics, set `member-stats.check-tracking` to `both`.
- For XP, enable [progression](faction-progression.md) and append `- {source: tasks, xp: 5, daily-limit: 3, cooldown-seconds: 300}` to `progression.sources`. Keep the existing rows required by other objectives. Use trusted managers and bounded rewards. If one check or mission contribution also completes a duty, both sources can earn XP. Any quest unlocked by that XP starts counting on the next qualifying action. Check-ins never grant duty rewards.
- `duties.gateway` defaults to false. Enable it for [private faction totals and webhook counts](../gateway.md#private-duty-totals). Duty titles, rosters and individual attendance stay in the plugin.
