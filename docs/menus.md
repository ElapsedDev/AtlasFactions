# Customize the dashboard

Start with `plugins/Factions/menus.yml`. Open `/f menu` as a member and take a screenshot of the current layout before editing. Back up the file. Merge the following fields into the existing `dashboard` section, keeping the other shortcuts.

```yaml
# menus.yml
dashboard:
  title: "&8Faction headquarters"
  rows: 4
  shortcuts:
    overview:
      slot: 4
      material: NETHER_STAR
      title: "&6&l<faction>"
      lore:
        - "&7Online &f<online>&7/&f<members>"
        - "&7Points &f<points>"
    activity:
      slot: 10
      material: WATCH
      title: "&eMember activity"
```

## Place a shortcut

Each row has nine slots. Count from zero at the top left. On the four-row dashboard, slot 4 is the center of the first row, slot 10 is the second cell of the second row and slot 35 is the bottom right. Keep destinations in separate slots. Use materials supported by your distribution.

- Keep the shortcut ID, such as `activity`. The ID selects the action. Setting `enabled: false` on an individual shortcut hides the button.
- Use the [dashboard tokens](features/faction-dashboard.md#server-settings) in titles and lore. Statistics footer slots are relative to the last row.
- Edit `dashboard.checks`, `dashboard.defense` and `dashboard.alert-settings` for [checks](features/defense-checks.md) and [alerts](features/coordination.md). Use `dashboard.stats` for the activity and contribution views.

## Customize progression

The bundled `achievements` and `perks` shortcuts use slots 18 and 25. Check for conflicts on customized dashboards. Under `dashboard.stats`, edit `achievements-title`, `perks-title` and `labels` to change the wording. The two entry templates share `<name>` and `<status>`.

| Template | Additional tokens |
| --- | --- |
| `achievement-entry` | `<tier>`, `<source>`, `<scope>`, `<target>`, `<progress>`, `<personal>`, `<xp>`, `<points>`, `<badge>`, `<title>` |
| `perk-entry` | `<id>`, `<category>`, `<level>`, `<requirement>`, `<effect>`, `<bonus>`, `<slots>`, `<used>`, `<remaining>`, `<action>` |

Keep `<action>` in the perk lore. It shows **View only** to players without management access and explains restrictions such as a full selection or a raid lock to managers. Edit `dashboard.stats.labels.perk-view-only` to change that message. The filtered lists use `dashboard.stats.no-active-perks` and `dashboard.stats.no-achievements` for empty results. [Perk settings](features/faction-progression.md#perks) determine eligibility.

## Check the result

Run `/f reload`, check the console, then reopen `/f menu`. Compare the result as an ordinary member and as a moderator. A hidden button can indicate a disabled command, a minimum role or a missing permission. Try the destination directly before changing the layout again.

## Other layouts

The [Faction Shop](features/faction-shop.md) and [TNT Fill](features/tnt-fill.md) pages include slot diagrams and examples. Those features have their own sections in `menus.yml`.

## Duties and attendance

[Duties and attendance](features/duties.md) use shortcuts `tasks` and `attendance` in slots 29 and 33 by default.
Use `dashboard.duties` for the title, rows (3–6), labels, buttons and cards. Button slots 0–8 refer to the last row.
The team and group buttons follow the viewer's current access. Set a shortcut or button's `enabled` to false to hide it.
Closing a menu, switching factions or losing access invalidates pending clicks.

Stock contribution cards from before duties or defense checks gain the missing totals on upgrade. Custom lore stays intact. To show the totals on a custom card, add `<tasks>`, `<wall-checks>` and `<buffer-checks>` to `dashboard.stats.contributions.lore`. See [optional rewards](features/duties.md#optional-rewards-and-sharing) for the settings that record duty completions.

## Recruitment

The [recruitment directory](features/recruitment.md) uses `dashboard.shortcuts` entries `profile`, `lff`, `recruit` and `applications` at slots 27, 28, 34 and 35. Members without inbox access see their own applications. Set a shortcut's `enabled` to false to hide it.

Use `dashboard.recruitment` for the title, row count (3 to 6), labels, cards and buttons. Button slots 0 to 8 are relative to the last row. Buttons can share a slot across separate views. Keep buttons on the same screen in distinct slots. Application dates use `member-stats.time-zone` from `factions.yml`. Selecting a closed entry in the faction history has no action.

## Competition views

In `menus.yml`, `dashboard.shortcuts.raids` and `dashboard.shortcuts.top` open raid reports and measured standings. Change their slots or set `enabled: false` to hide a shortcut. Both views share `dashboard.stats.rows`, the existing pagination footer and `member-stats.time-zone` in `factions.yml`.

Under `dashboard.stats`, use `raids-title`, `raid-report`, `raid-participant`, `raid-milestone` and `raid-stats` for the [report browser](features/raid-timers-and-grace.md#raid-reports). Configure the [ranking board](features/faction-top.md#historical-standings) with `top-title`, `top-row`, `top-sample` and `top-unranked`. The `buttons` section accepts `raid-timeline`, `raid-history`, `raid-summary` and `payout`. Slots are relative to the last row. `labels` supplies category and result names.
