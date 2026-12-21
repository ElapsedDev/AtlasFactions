# Feature toggles

Edit the named file under `plugins/Factions/`. Find the existing section, set the switch to `true` or `false` without quotes, then run `/f reload` and reopen the menu. Restart after changing commands registered at startup. Check the result with an ordinary member account.

Each table shows the bundled default. Dots describe nested YAML keys. For example, to keep levels and quests but turn off achievements and perks, merge these values into `factions.yml`.

```yaml
# factions.yml
progression:
  enabled: true
  levels-enabled: true
  quests-enabled: true
  achievements:
    enabled: false
  perks:
    enabled: false
```

**Choose the right control.** Hiding a shortcut leaves the command available. Turning off a command can leave tracking, stored balances or existing benefits in place. Use [permissions](permissions.md) and [faction actions](features/ranks-and-permissions.md) to limit access by player or role. Back up the data directory before changing seasons.

## Progression and rewards

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `progression.enabled` | false | Master switch for levels, quests, achievements and perks. Turning it off preserves saved progress. |
| `progression.levels-enabled` | true | XP and levels. When off, level requirements use level zero, including perk slots and shop gates. |
| `progression.quests-enabled` | true | Daily and weekly quests. The separate mission system still runs. |
| `progression.achievements.enabled` | false | Tier progress, rewards and the achievements menu. Required achievements cannot unlock perks while off. |
| `progression.achievements.showcase` | true | Earned badges and titles on `/f show`. |
| `progression.perks.enabled` | false | Perk menus, management and bonuses. Extra warp capacity stops applying. Saved destinations remain. |
| `progression.perks.raid-lock` | true | Prevent perk changes for both factions during raids. Cooldowns still apply when off. |
| `progression.include-alts` | false | Alt participation and access to progression views. Alts cannot manage perks. |
| `progression.announcements` | true | In-game reward messages. Rewards and webhook events have separate controls. |
| `progression.gateway` | true | Progression fields, contribution XP and progression events sent to AtlasGateway. |

To offer just one perk, keep only that entry in `progression.perks.entries`. Keep at least one entry in each enabled reward list. On an achievement entry, `hidden: true` hides the goal until earned and `permanent: true` carries progress across seasons. Both default to false. Omit `commands` to skip external rewards. Keep IDs stable as described in [Faction progression](features/faction-progression.md).

## Dashboard and member statistics

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.menu` | true | Open the faction dashboard. Direct commands work independently. |
| `commands.activity` | true | Activity and playtime views. |
| `commands.contributions` | true | Member contribution view. |
| `member-stats.enabled` | true | Collect statistics and show both views and check rankings. Turning it off preserves existing totals. |
| `member-stats.include-alts` | false | Include alts in statistics. Listing them still requires access to the alt list. |
| `commands.player-settings` | true | Open personal settings. |
| `commands.login-monitor` | true | Change login monitoring with `/f logins`. |
| `commands.logs` | true | View faction logs. This controls access to history. |
| `commands.inspect-mode` | true | Toggle block inspection when the CoreProtect adapter is available. |
| `commands.inventory-see` | true | Inspect a teammate with `/f invsee <player>`. The view closes on refresh if access or membership changes. |
| `commands.spawner-monitor` | true | Spawner notification setting, command and delivery. The stored preference is kept. |
| `commands.low-power` | true | List members with low power. |

Use `member-stats.metrics` to select the counters you want. For wall and buffer totals, use `member-stats.check-tracking` with `auto`, `both`, `walls`, `buffers` or `none`. These settings are independent of [check timers](features/defense-checks.md) and progression credit.

| `menus.yml` | Default | What it controls |
| --- | --- | --- |
| `dashboard.stats.player-heads` | true | Use player heads for statistics entries. |

To hide a button, add `enabled: false` to that item under `dashboard.shortcuts`, `dashboard.checks.buttons`, `dashboard.defense.buttons`, `dashboard.alert-settings.buttons` or `dashboard.stats.buttons`. Buttons default to visible when the destination is available. Keep the existing slot and display settings.

## Checks and reminders

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.check` | true | Check panel, confirmations and running timers for both areas. |
| `commands.checks` | true | Recent history and access to check rankings. |
| `checks.rankings-enabled` | true | Check rankings. Requires history, member statistics and tracking for at least one check type. |
| `wall-checks.enabled` | true | Wall timer and confirmations. |
| `wall-checks.notify-overdue` | true | Overdue wall notifications. |
| `wall-checks.require-location` | true | Require the checker to stand in a base chunk. |
| `wall-checks.pause-during-grace` | true | Pause wall checks during grace. |
| `wall-checks.pause-during-shield` | true | Pause wall checks during an active shield. |
| `buffer-checks.enabled` | true | Buffer timer and confirmations. |
| `buffer-checks.notify-overdue` | true | Overdue buffer notifications. |
| `buffer-checks.require-location` | true | Require an eligible claim outside the base and within the configured radius. |
| `buffer-checks.pause-during-grace` | true | Pause buffer checks during grace. |
| `buffer-checks.pause-during-shield` | true | Pause buffer checks during an active shield. |

For a quiet timer, set `reminder-minutes: 0` and `notify-overdue: false` in that area. To switch off checks and their history views, set both `commands.check` and `commands.checks` to false. The [defense dashboard](features/coordination.md) has its own switch.

## Alerts and coordination

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `coordination.enabled` | true | Defense dashboard, alerts, rally points and pings. Separate check commands can stay enabled. |
| `coordination.commands.defense.enabled` | true | Defense dashboard. |
| `coordination.commands.alerts.enabled` | true | History and delivery of regular, panic and automatic raid alerts. |
| `coordination.commands.alert.enabled` | true | Send alerts, including presets. |
| `coordination.commands.panic.enabled` | true | Call for help at the sender's position. |
| `coordination.commands.alerts-settings.enabled` | true | Open personal notification preferences. |
| `coordination.commands.rally.enabled` | true | Rally lookup, setting, clearing, pings and marker guidance. |
| `coordination.commands.rally-set.enabled` | true | Set or replace the rally point. |
| `coordination.commands.rally-clear.enabled` | true | Clear the rally point early. |
| `coordination.commands.ping.enabled` | true | Share a temporary ping. |
| `coordination.include-alts` | false | Allow alts to participate in coordination. |
| `coordination.custom-messages` | true | Accept free text in alerts. Turn off for presets only. |
| `coordination.raid-start-alerts` | false | Automatically notify the defending faction when a raid opens. |
| `coordination.titles` | true | On-screen alert titles. |
| `coordination.clickable-coordinates` | true | Clickable location suggestions in chat. |
| `coordination.action-bar` | true | Navigation guidance in the action bar. |
| `coordination.compass` | false | Optional compass tracking on supported servers. Folia leaves compasses alone. |

Set `coordination.alert-sound` and `coordination.panic-sound` to empty strings to silence the sounds. Members can also mute individual channels in `/f alerts settings`.

## Duties and attendance

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `duties.enabled` | true | Master switch for [duties and attendance](features/duties.md). Saved deadlines continue to run. |
| `duties.attendance` | true | Weekly reporting, inactivity notices, events and check-ins. |
| `duties.events` | true | Timed event assignments and check-ins. Requires attendance. |
| `duties.groups` | true | Named rosters, new group assignments and group standings. Existing shifts retain their owners. |
| `duties.rotations` | true | New wall and buffer rotations. Requires groups and tracking. |
| `duties.tracking` | true | Create and advance automatic check and mission duties. |
| `duties.rewards` | false | Allow completed duties to credit the optional `tasks` metric and XP source. |
| `duties.gateway` | false | Enable [private totals and event counts](gateway.md#private-duty-totals) for linked factions. |

## Recruitment

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `recruitment.enabled` | true | Master switch for [profiles, listings and applications](features/recruitment.md). Hides the commands and shortcuts without deleting saved data. |
| `recruitment.profiles` | true | Player profiles, looking for faction directory and direct invitations from that directory. |
| `recruitment.listings` | true | Faction directory, applications and recruitment sharing through AtlasGateway. Direct invitations from enabled player profiles still work when this is off. |
| `recruitment.applications` | true | Application submission, review, history and optional inbox counts. |
| `recruitment.statistics` | true | Allow players to opt in to sharing kills, deaths and K/D at publication. |
| `recruitment.notes` | true | Recruiter notes on active applications. Hides saved notes when disabled. |
| `recruitment.notifications` | true | Online alerts for new applications and decisions. Regular invitation messages still apply. |
| `recruitment.gateway` | false | Allow private [faction snapshots and events](gateway.md#private-recruitment-snapshots) when AtlasGateway is enabled. |

## Membership and communication

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.roster` | true | Roster commands and required spots for regular recruits outside grace. |
| `commands.alt` | true | Alt commands and invitations. Invited players with `factions.alts` can join without a regular roster spot. |
| `commands.rules` | true | Read and manage faction rules. |
| `commands.announcements` | true | Send new faction announcements. Existing messages are kept. |
| `commands.reserve` | true | Let staff reserve names. Existing reservations still apply to creation and renaming. |
| `commands.self-coords` | true | Share coordinates with `/f coords`. |
| `commands.near` | true | Find nearby faction members. |
| `commands.focus` | true | Register the focus command for marking a target. |
| `commands.paypal` | true | Register payout contact commands. This records contact information only. |
| `faction-settings.max-relations.enabled` | true | Enforce configured relation limits. The bundled caps allow zero allies and truces. |
| `faction-settings.broadcast.creation` | true | Announce faction creation. |
| `faction-settings.broadcast.open` | false | Announce changes to open recruitment. |
| `faction-settings.broadcast.disband` | false | Announce disbanding. |
| `faction-settings.minimal-show` | false | Hide selected empty lines in the faction profile. |
| `help-settings.auto` | false | Build help from accessible commands instead of the configured help book. |

**Recruitment.** With the [roster](features/faction-roster.md) off, private factions still require an invitation. Full factions reject ordinary joins without removing offline members. [Bans](features/invitations-and-bans.md) apply to the joining player. Restart after changing `commands.roster`, `commands.focus`, `commands.fly` or `commands.paypal` to refresh command registration.

For chat, review `factionOnlyChat` and `chatTagEnabled` in `conf.json`. These control faction chat modes and AtlasFactions chat tags respectively. Other chat plugins can handle the display.

## Travel and land

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.faction-homes` | true | Set and visit the faction home. Death respawns use separate settings. |
| `commands.warp` | true | Create, use and delete faction warps. |
| `commands.stuck` | true | Request an escape with `/f stuck`. |
| `commands.wild` | true | Random wilderness travel. |
| `commands.corners` | true | World corner panels. |
| `commands.wand` | true | Staff selection wand commands and block selections. |
| `commands.fly` | true | Register and use faction flight. Also check the flight setting in `menus.yml`. |
| `commands.fly-particles` | true | Particle selection and flight particle effects. |
| `commands.see-chunk` | true | Display chunk boundaries. |
| `faction-settings.title-bar.enabled` | true | Territory titles when crossing claims. |
| `faction-settings.allow-overclaim` | true | Allow eligible factions to take exposed land from an underpowered faction. |
| `faction-settings.disable-pistons-in-territory` | false | Turn on the piston restriction in faction territory. |
| `faction-settings.hcf-enabled` | false | Relax certain interaction checks when the owning faction has more land than power. |
| `faction-settings.raidable` | false | Show raidability through tags and placeholders. |
| `faction-settings.dtr` | false | Include deaths until raidable in the raidable tag when enabled. |
| `anti-sethome.enabled` | true | Check online players' [EssentialsX homes](integrations.md#essentialsx) on other factions' land. Recheck the location before removal after the grace period. |

| `menus.yml` | Default | What it controls |
| --- | --- | --- |
| `fly-settings.enabled` | true | Flight feature and its control task. |
| `warp-settings.cost.enabled` | false | Fees for unprotected menu warps. [Direct commands and password replies](features/homes-and-warps.md#warmups-and-fees) remain exempt. |

In `conf.json`, `homesTeleportCommandEnabled` controls the home teleport command. Set `homesTeleportToOnDeath` to false to disable respawning at the faction home.

To keep Atlas warmups with [EssentialsX](integrations.md#essentialsx) installed, stop the server and set the existing `homesTeleportCommandEssentialsIntegration` field to false. In versioned `conf.json` files, edit the field inside `data`. Home protection uses its own switch.

## Vaults, shop and upgrades

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.vault` | true | Enable the balance selector and detail screens. Turning it off closes open views on the next action or refresh. The individual command groups work independently. |
| `commands.chest` | true | Shared chest and staff preview. Disabling closes staff previews on refresh and preserves stored items. |
| `commands.missions` | true | Mission selection, progress and rewards. Paused goals remain saved. Atlas rechecks access when the picker stops. |
| `commands.money-vault` | true | Bank commands, including deposits and withdrawals. Cash transfers require an economy provider. |
| `commands.exp-vault` | true | Experience vault commands. |
| `commands.drain` | true | Transfer eligible members' funds using the separate drain command. |
| `commands.tnt` | true | TNT balance, deposits, withdrawals and staff adjustments. |
| `commands.tnt-fill` | true | TNT Fill and the dispenser menu. Both loading and returning TNT require current access. Disable this alongside `commands.tnt` to turn off both routes. |
| `commands.tnt-vault` | true | TNT commands, fill, balance views and stacked creeper deposits. Excess TNT drops. When off, open TNT views close on refresh, rewards drop and stored TNT stays in place. |
| `commands.points` | true | Balance and administrative point commands. Reward credits and point spending have separate controls. |
| `commands.faction-shop` | true | Open the shop and buy offers. |
| `commands.upgrades` | true | Open the [upgrade menu](features/faction-upgrades.md). Disabled features lose their offers. Purchased capacities remain saved. |

| `menus.yml` | Default | What it controls |
| --- | --- | --- |
| `upgrade-settings.enabled` | true | Purchases and passive crop, XP, redstone and spawner effects. Preserve purchased capacities and shield duration. |
| `upgrade-settings.vault` | true | Charge the buyer's economy balance when true or faction points when false. Match the item lore to the currency. |
| `tntfill-settings.strict-fill` | true | Treat the typed fill amount as the target per dispenser. The menu adds its selected quantity. |

To disable one [shop offer](features/faction-shop.md), set its `commands` list to `[]`. Use the `CHEST` and `MISSION_CONTROL` faction actions for role permissions.

## Raids and competition

| `factions.yml` | Default | What it controls |
| --- | --- | --- |
| `commands.faction-shields` | true | Open the shield selector. An existing active shield can still protect the base. |
| `commands.base-region` | true | Select a base and receive missing-base reminders. Disabling prevents pending scans from replacing the existing region. |
| `commands.strikes` | true | Giving, inspecting and removing strikes. Existing records remain. |
| `commands.raidclaims` | true | Open and use the temporary raid claim panel. Existing temporary claims keep their expiry. |
| `faction-settings.toggles.shields_lock` | false | Allow shield changes when true. The default locks changes until staff use `/f lockshield`. |
| `faction-settings.toggles.grace` | false | Grace rules for raids, recruitment and check pauses. |
| `faction-settings.toggles.sotw` | false | Start-of-the-world restrictions on flight. |
| `faction-settings.prevent-self-explosion-in-land` | true | Cancel explosions attributed to the faction in its own land. |
| `baseregion-notification.enabled` | true | Remind factions that need a base region. |
| `raid-reports.enabled` | true | Collect and view [raid reports](features/raid-timers-and-grace.md#raid-reports). Existing timers and audit logs are independent. |
| `raid-reports.include-alts` | false | Allow alts with the required role and permission to open reports. |
| `raid-reports.pvp` | true | Count new PvP kills and deaths between the paired factions at the base. |
| `raid-reports.confirm-breaches` | true | Staff may confirm a breach during an active timer. |
| `raid-reports.gateway` | false | Share raid summaries and breach and end events with linked keys. |
| `factiontop-settings.history.enabled` | true | Record [complete rounds](features/faction-top.md#historical-standings), enable the board, comparisons, history and trend placeholders. |
| `factiontop-settings.history.open-menu` | false | Open the board by default on `/f top` for players when history is enabled. |
| `factiontop-settings.history.gateway` | false | Share a linked faction's measured history with its keys. |
| `factiontop-settings.enabled` | true | Faction Top commands, scans, ranking placeholders, leader credit and gateway standings. |
| `faction-settings.ftop-value-inside-baseregion-only` | true | Limit valuation to claims in the selected base region. Turn off to consider other owned claims too. |
| `factiontop-settings.broadcast-changes.enabled` | true | Announce eligible changes in Faction Top standings. Scans still run when off. |

| `menus.yml` | Default | What it controls |
| --- | --- | --- |
| `shield-settings.enabled` | true | Shield selection and protection. Saved schedules remain available when re-enabled. |
| `raidtimer-settings.enabled` | true | Starts and renewals. Turning it off keeps active raids on their countdown. Temporary raid claims have their own switch. |

Use the `BASEREGION` faction action to limit base selection. Use `factions.top` and `factions.raidtimer` to restrict viewing access without stopping timers or scans.

## AtlasGateway and compatibility settings

| `config.yml` | Default | What it controls |
| --- | --- | --- |
| `gateway.enabled` | false | Connect the Minecraft plugin to the separate gateway process. Turning off sync leaves the external service running. |
| `gateway.member-stats` | false | Include member contribution data when statistics are enabled. |
| `gateway.coordinates` | false | Include location details in supported events. Free-text alerts can still contain coordinates typed by players. |
| `gateway.portal` | false | Allow the optional [portal integration](gateway.md) for linked players. |
| `gateway.web-chat` | false | Allow faction chat through the portal with player approval. |
| `gateway.server-chat` | false | Allow public chat with `factions.webchat.server`, 2FA and separate player approval. |

Use `gateway.top-entries: 0` to omit standings. To keep progression local, turn off `progression.gateway` in `factions.yml`. Review [gateway setup and subscriptions](gateway.md) before enabling outbound delivery.

### Settings with limited or no effect

These keys remain in the bundled files for compatibility. Use the controls below when deciding what to offer players.

| `factions.yml` | Default | Current behavior |
| --- | --- | --- |
| `commands.disguises` | false | Disguises are retired. There is no registered disguise command. |
| `commands.discord` | true | The community command tree does not register the legacy Discord commands. Use AtlasGateway for notifications. |
| `faction-settings.wand-regions` | false | Use `commands.wand` for staff selections. |
| `faction-settings.see-chunk.particles` | true | Use `commands.see-chunk` for the boundary display. |
| `faction-settings.toggles.spawner_lock` | false | The staff command changes this flag. Spawner protection does not enforce it. |
| `faction-settings.anti-tracker-bot` | true | Does not reliably mask placeholders. Remove sensitive fields from public profile and list templates. |

| `menus.yml` | Default | Current behavior |
| --- | --- | --- |
| `fly-settings.auto-enable` | true | No independent automatic flight switch. Use `fly-settings.enabled` to disable flight. |
