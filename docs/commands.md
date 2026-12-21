# Commands and aliases

Select a command to see its syntax and examples in the feature guide. Use `/f` or `/factions` for help in game. This index follows the [tested command tree](testing.md#command-and-gameplay-tests) with bundled settings, including `inspect` when a block history provider is available.

## Reading the index

- **Aliases** replace the final word. A parent alias works with its subcommands too. For example, `/f money deposit 100` can also be written `/f bank d 100`.
- **Args** counts words after the command path. `0..1` means one optional argument. `1..*` means at least one. Use `/f help` for in-game syntax.
- **Sender** is the routing requirement. `any` includes console, `player` requires a player and `member` requires faction membership. Individual handlers can still require a target, role, feature or integration.
- **Access** shows the player check. **Bukkit** requires the listed [node](permissions.md) and any minimum rank. **Faction** checks the named [action](features/ranks-and-permissions.md) instead. A fallback rank applies only when that action is undefined.
- On faction routes, **tab** labels the registered node used for tab completion. **tab + console** means console also needs the node. Denying that node alone does not block a player from running the action.
- Administrative lock blocks normal routes. Exceptions are marked **lock exempt**.

<!-- inventory -->

## A–C

| Command | Aliases | Args | Sender | Access |
| --- | --- | --- | --- | --- |
| [`/f achievements`](features/faction-progression.md) | `achievement` | `0..1` | member | Bukkit `factions.achievements` · recruit |
| [`/f activity`](features/faction-dashboard.md) | `playtime` | `0..0` | member | Bukkit `factions.activity` · recruit |
| [`/f admin`](features/ranks-and-permissions.md) | `setadmin`, `leader`, `setleader` | `1..1` | any | Bukkit `factions.admin` · leader |
| [`/f ahome`](features/staff-commands.md) | — | `1..1` | member | Bukkit `factions.ahome` · **lock exempt** |
| [`/f alert`](features/coordination.md) | — | `1..*` | member | Bukkit `factions.alert` · moderator |
| [`/f alerts settings`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.alerts.settings` · recruit |
| [`/f alerts`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.alerts` · recruit |
| [`/f ally`](features/diplomacy.md) | — | `1..1` | member | Bukkit `factions.relation` · moderator |
| [`/f alt close`](features/alternate-accounts.md) | — | `0..0` | member | Faction `ALT_OPEN_CLOSE` · tab `factions.alts` |
| [`/f alt invite`](features/alternate-accounts.md) | — | `1..1` | member | Faction `ALT_INVITE` · tab `factions.invite` |
| [`/f alt join`](features/alternate-accounts.md) | — | `1..1` | player | Bukkit `factions.alts` |
| [`/f alt kick`](features/alternate-accounts.md) | — | `1..1` | member | Faction `ALT_KICK` · tab `factions.alts` |
| [`/f alt list`](features/alternate-accounts.md) | — | `0..0` | member | Faction `ALT_LIST` · tab `factions.alts` |
| [`/f alt open`](features/alternate-accounts.md) | — | `0..0` | member | Faction `ALT_OPEN_CLOSE` · tab `factions.alts` |
| [`/f alt revoke`](features/alternate-accounts.md) | — | `1..1` | member | Faction `ALT_INVITE` · tab `factions.alts` |
| [`/f alt`](features/alternate-accounts.md) | `alts` | `0..0` | member | Bukkit `factions.alts` |
| [`/f ann`](features/faction-chat-and-rules.md) | `announce`, `broadcast` | `1..*` | member | Bukkit `factions.announce` |
| [`/f api`](gateway.md) | — | `0..2` | member | Bukkit `factions.api` · leader |
| [`/f applications`](features/recruitment.md) | — | `0..*` | player | Bukkit `factions.applications` |
| [`/f apply`](features/recruitment.md) | — | `1..*` | player | Bukkit `factions.apply` |
| [`/f attendance`](features/duties.md) | — | `0..*` | member | Bukkit `factions.attendance` |
| [`/f autoclaim`](features/land-claims-and-power.md) | — | `0..1` | player | Faction `CLAIM` · tab `factions.autoclaim` |
| [`/f ban`](features/invitations-and-bans.md) | — | `1..1` | member | Faction `BAN` · tab `factions.ban` |
| [`/f banlist`](features/invitations-and-bans.md) | `bans`, `banl` | `0..1` | member | Bukkit `factions.ban` |
| [`/f bypass`](features/staff-commands.md) | — | `0..1` | player | Bukkit `factions.bypass` |
| [`/f chat`](features/faction-chat-and-rules.md) | `c` | `0..1` | member | Bukkit `factions.chat` |
| [`/f chatspy`](features/staff-commands.md) | `cs` | `0..1` | player | Bukkit `factions.chatspy` |
| [`/f check buffers`](features/defense-checks.md) | — | `0..0` | member | Bukkit `factions.check.buffers` · recruit |
| [`/f check walls`](features/defense-checks.md) | — | `0..0` | member | Bukkit `factions.check.walls` · recruit |
| [`/f check`](features/defense-checks.md) | — | `0..0` | member | Bukkit `factions.check` · recruit |
| [`/f checks top`](features/defense-checks.md) | — | `0..0` | member | Bukkit `factions.checks.top` · recruit |
| [`/f checks`](features/defense-checks.md) | — | `0..1` | member | Bukkit `factions.checks` · recruit |
| [`/f chest`](features/faction-chest-and-vaults.md) | — | `0..1` | member | Faction `CHEST` · tab `factions.chest` |
| [`/f claim`](features/land-claims-and-power.md) | — | `0..2` | player | Faction `CLAIM` · tab `factions.claim` |
| [`/f claimat`](features/territory-map-and-corners.md) | — | `3..4` | member | Faction `CLAIM` · tab `factions.claimat` |
| [`/f claimline`](features/land-claims-and-power.md) | `cl` | `0..3` | member | Faction `CLAIM` · tab `factions.claim.line` |
| [`/f co`](features/ranks-and-permissions.md) | `setcoleader`, `coleader`, `setco` | `1..1` | member | Bukkit `factions.coleader` · leader |
| [`/f config`](features/staff-commands.md) | — | `2..*` | any | Bukkit `factions.config` |
| [`/f contributions`](features/faction-dashboard.md) | — | `0..0` | member | Bukkit `factions.contributions` · moderator |
| [`/f coords`](features/flight-and-player-settings.md) | `coord` | `0..0` | member | Bukkit `factions.coords` |
| [`/f corners`](features/territory-map-and-corners.md) | `corner` | `0..0` | player | Bukkit `factions.corner` |
| [`/f create`](features/faction-profiles.md) | — | `1..1` | player | Bukkit `factions.create` |

## D–H

| Command | Aliases | Args | Sender | Access |
| --- | --- | --- | --- | --- |
| [`/f defaultrole`](features/ranks-and-permissions.md) | `defaultrank`, `default`, `def` | `1..1` | member | Faction `DEFAULT_RANK` · tab `factions.defaultrank` |
| [`/f defense`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.defense` · recruit |
| [`/f deinvite`](features/invitations-and-bans.md) | `deinv` | `0..1` | member | Faction `INVITE` · tab `factions.deinvite` |
| [`/f delwarp`](features/homes-and-warps.md) | `dw`, `deletewarp` | `1..1` | member | Bukkit `factions.setwarp` |
| [`/f demote`](features/ranks-and-permissions.md) | — | `1..1` | member | Faction `PROMOTE` · tab `factions.promote` |
| [`/f desc`](features/faction-profiles.md) | `description` | `1..*` | member | Faction `DESCRIPTION` · tab `factions.description` |
| [`/f disband`](features/faction-profiles.md) | — | `0..1` | any | Faction `DISBAND` · tab + console `factions.disband` |
| [`/f drain`](features/faction-bank.md) | — | `1..1` | member | Faction `DRAIN` · tab `factions.drain` |
| [`/f enemy`](features/diplomacy.md) | — | `1..1` | member | Bukkit `factions.relation` · moderator |
| [`/f exp add`](features/experience-vault.md) | `a` | `2..2` | any | Bukkit `factions.exp.admin` |
| [`/f exp balance`](features/experience-vault.md) | `bal`, `b` | `0..1` | member | Bukkit `factions.vault` |
| [`/f exp deposit`](features/experience-vault.md) | `d` | `1..1` | member | Bukkit `factions.vault` |
| [`/f exp remove`](features/experience-vault.md) | `r` | `2..2` | any | Bukkit `factions.exp.admin` |
| [`/f exp withdraw`](features/experience-vault.md) | `w` | `1..1` | member | Bukkit `factions.vault` |
| [`/f exp`](features/experience-vault.md) | — | `0..0` | member | Bukkit `factions.vault` |
| [`/f fly`](features/flight-and-player-settings.md) | — | `0..1` | member | Faction `FLY` · tab `factions.fly` |
| [`/f focus`](features/flight-and-player-settings.md) | — | `1..1` | member | Faction `FOCUS` · tab `factions.focus` |
| [`/f grace`](features/raid-timers-and-grace.md) | — | `0..0` | player | Bukkit `factions.grace` |
| [`/f health`](features/staff-commands.md) | — | `0..0` | any | Bukkit `factions.health` |
| [`/f help`](features/staff-commands.md) | `h`, `?` | `0..1` | any | Bukkit `factions.help` |
| [`/f home`](features/homes-and-warps.md) | — | `0..0` | member | Faction `HOME` · tab `factions.home` |

## I–O

| Command | Aliases | Args | Sender | Access |
| --- | --- | --- | --- | --- |
| [`/f ignore`](features/faction-chat-and-rules.md) | — | `1..1` | member | Bukkit `factions.ignore` |
| [`/f inspect`](features/faction-logs-and-inspection.md) | `ins` | `0..0` | member | Bukkit `factions.inspect` |
| [`/f invite list`](features/invitations-and-bans.md) | — | `0..0` | member | Bukkit `factions.showinvites` |
| [`/f invite`](features/invitations-and-bans.md) | `inv` | `1..1` | player | Faction `INVITE` · tab `factions.invite` |
| [`/f invsee`](features/faction-chest-and-vaults.md) | `inventory` | `1..1` | member | Faction `INVENTORY_SEE` · tab `factions.inventorysee` |
| [`/f join`](features/invitations-and-bans.md) | — | `1..2` | player | Bukkit `factions.join` |
| [`/f kick`](features/invitations-and-bans.md) | — | `1..1` | member | Faction `KICK` · tab `factions.kick` |
| [`/f leave`](features/faction-profiles.md) | — | `0..0` | member | Bukkit `factions.leave` |
| [`/f levels`](features/faction-progression.md) | `level` | `0..0` | member | Bukkit `factions.levels` · recruit |
| [`/f lff`](features/recruitment.md) | — | `0..*` | player | Bukkit `factions.lff` |
| [`/f link`](gateway.md) | — | `0..1` | member | Bukkit `factions.link` |
| [`/f list`](features/faction-profiles.md) | `ls` | `0..1` | player | Bukkit `factions.list` |
| [`/f lock`](features/staff-commands.md) | — | `0..1` | any | Bukkit `factions.lock` · **lock exempt** |
| [`/f lockshield`](features/base-regions-and-shields.md) | `shieldlock` | `0..0` | any | Bukkit `factions.shields.admin` |
| [`/f lockspawners`](features/raid-timers-and-grace.md) | `spawnerlock` | `0..0` | player | Bukkit `factions.lockspawners` |
| [`/f login`](features/flight-and-player-settings.md) | `logins`, `logout`, `logouts` | `0..0` | member | Bukkit `factions.monitorlogins` |
| [`/f logs`](features/faction-logs-and-inspection.md) | `log` | `0..1` | member | Faction `AUDIT` · tab `factions.audit` |
| [`/f lowpower`](features/land-claims-and-power.md) | — | `0..0` | member | Bukkit `factions.power.any` |
| [`/f map`](features/territory-map-and-corners.md) | — | `0..1` | player | Bukkit `factions.map` |
| [`/f mapheight`](features/territory-map-and-corners.md) | `mh` | `0..1` | player | Bukkit `factions.mapheight` |
| [`/f menu`](features/faction-dashboard.md) | — | `0..0` | member | Bukkit `factions.menu` |
| [`/f mission`](features/faction-missions.md) | — | `0..0` | member | Faction `MISSION_CONTROL` · tab `factions.permissions` |
| [`/f mod`](features/ranks-and-permissions.md) | `setmod`, `officer`, `setofficer` | `1..1` | member | Bukkit `factions.mod` |
| [`/f money add`](features/faction-bank.md) | `a` | `2..2` | any | Bukkit `factions.bank.admin` |
| [`/f money balance`](features/faction-bank.md) | `bal`, `b` | `0..0` | member | Bukkit `factions.bank` |
| [`/f money deposit`](features/faction-bank.md) | `d` | `1..1` | member | Faction `BANK_DEPOSIT` · tab `factions.bank` |
| [`/f money remove`](features/faction-bank.md) | `r` | `2..2` | any | Bukkit `factions.bank.admin` |
| [`/f money withdraw`](features/faction-bank.md) | `w` | `1..1` | member | Faction `BANK_WITHDRAW` · tab `factions.bank` |
| [`/f money`](features/faction-bank.md) | `bank` | `0..0` | member | Bukkit `factions.bank` |
| [`/f near`](features/flight-and-player-settings.md) | `nearby` | `0..0` | member | Bukkit `factions.near` |
| [`/f neutral`](features/diplomacy.md) | — | `1..1` | member | Bukkit `factions.relation` · moderator |
| [`/f ninja`](features/flight-and-player-settings.md) | `stealth` | `0..0` | member | Bukkit `factions.stealth` |
| [`/f open`](features/faction-profiles.md) | — | `0..1` | member | Faction `OPEN` · tab `factions.open` |
| [`/f owner`](features/land-claims-and-power.md) | — | `0..1` | member | Faction `CLAIM` · tab `factions.owner` |
| [`/f ownerlist`](features/land-claims-and-power.md) | — | `0..0` | member | Bukkit `factions.ownerlist` |

## P–R

| Command | Aliases | Args | Sender | Access |
| --- | --- | --- | --- | --- |
| [`/f panic`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.panic` · normal |
| [`/f particle`](features/flight-and-player-settings.md) | `particles` | `0..0` | member | Bukkit `factions.particles` |
| [`/f perks`](features/faction-progression.md) | `perk` | `0..2` | member | Bukkit `factions.perks` · recruit |
| [`/f perm`](features/ranks-and-permissions.md) | `perms`, `permission`, `permissions` | `0..0` | member | Faction `PERMISSION` · tab `factions.permissions` |
| [`/f permanent`](features/staff-commands.md) | — | `1..1` | any | Bukkit `factions.setpermanent` |
| [`/f permanentpower`](features/staff-commands.md) | — | `2..2` | any | Bukkit `factions.setpermanentpower` |
| [`/f ping`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.ping` · normal |
| [`/f pm`](features/staff-commands.md) | `mp`, `modifypower`, `modpower` | `2..2` | any | Bukkit `factions.modifypower` |
| [`/f points balance`](features/faction-points.md) | `bal`, `b` | `0..1` | member | Bukkit `factions.vault` |
| [`/f points clear`](features/faction-points.md) | `cl` | `1..1` | any | Bukkit `factions.points.manage` |
| [`/f points give`](features/faction-points.md) | `add` | `2..2` | any | Bukkit `factions.points.manage` |
| [`/f points remove`](features/faction-points.md) | `take` | `2..2` | any | Bukkit `factions.points.manage` |
| [`/f points`](features/faction-points.md) | `point` | `0..0` | any | Bukkit `factions.points` |
| [`/f power`](features/land-claims-and-power.md) | `pow` | `0..1` | any | Bukkit `factions.power` |
| [`/f powerboost`](features/staff-commands.md) | — | `3..3` | any | Bukkit `factions.powerboost` |
| [`/f profile`](features/recruitment.md) | — | `0..1` | player | Bukkit `factions.profile` |
| [`/f promote`](features/ranks-and-permissions.md) | `promo` | `1..1` | member | Faction `PROMOTE` · tab `factions.promote` |
| [`/f ptop`](features/faction-top.md) | — | `0..*` | any | Bukkit `factions.top` |
| [`/f quests`](features/faction-progression.md) | `quest` | `0..0` | member | Bukkit `factions.quests` · recruit |
| [`/f r`](features/faction-chat-and-rules.md) | `rule`, `rules` | `0..*` | member | Bukkit `factions.rules` |
| [`/f raid`](features/raid-timers-and-grace.md) | `raidtimer` | `0..0` | member | Bukkit `factions.raidtimer` |
| [`/f raidclaim`](features/raid-claims.md) | `raidclaims`, `rclaims`, `rc` | `0..0` | member | Faction `RAID_CLAIM` · tab `factions.raidclaim` |
| [`/f raidinfo`](features/raid-timers-and-grace.md) | — | `1..1` | player | Bukkit `factions.raidtimer` |
| [`/f raids`](features/raid-timers-and-grace.md) | — | `0..1` | member | Bukkit `factions.raids` · recruit |
| [`/f rally clear`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.rally.clear` · moderator |
| [`/f rally set`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.rally.set` · moderator |
| [`/f rally`](features/coordination.md) | — | `0..0` | member | Bukkit `factions.rally` · recruit |
| [`/f rcontrol`](features/raid-timers-and-grace.md) | `raidcontrol` | `0..2` | player | Bukkit `factions.bypass` |
| [`/f recruit`](features/recruitment.md) | — | `0..*` | player | Bukkit `factions.recruit` |
| [`/f recruitadmin`](features/recruitment.md) | — | `3..3` | player | Bukkit `factions.recruit.admin` |
| [`/f reload`](features/staff-commands.md) | — | `0..0` | any | Bukkit `factions.reload` |
| [`/f reserve`](features/staff-commands.md) | — | `2..2` | any | Bukkit `factions.reserve` |
| [`/f resetshield`](features/base-regions-and-shields.md) | `shieldreset` | `1..1` | any | Bukkit `factions.shields.admin` |
| [`/f roster add`](features/faction-roster.md) | — | `1..1` | member | Faction `ROSTER` · tab `factions.invite` |
| [`/f roster list`](features/faction-roster.md) | — | `0..0` | member | Faction `ROSTER` · tab `factions.roster` |
| [`/f roster remove`](features/faction-roster.md) | — | `1..1` | member | Faction `ROSTER` · tab `factions.roster` |
| [`/f roster`](features/faction-roster.md) | `rosters` | `0..0` | member | Faction `ROSTER` · tab `factions.roster` |

## S–Z

| Command | Aliases | Args | Sender | Access |
| --- | --- | --- | --- | --- |
| [`/f safeunclaimall`](features/staff-commands.md) | `safedeclaimall` | `0..1` | any | Bukkit `factions.managesafezone` |
| [`/f saveall`](features/staff-commands.md) | `save` | `0..0` | any | Bukkit `factions.save` |
| [`/f seechunk`](features/territory-map-and-corners.md) | `sc` | `0..0` | player | Bukkit `factions.seechunk` |
| [`/f seepaypal`](features/faction-payout-contact.md) | — | `0..1` | any | Bukkit `factions.bypass` |
| [`/f setbaseregion`](features/base-regions-and-shields.md) | `setregion`, `shieldregion` | `0..1` | member | Faction `BASEREGION` · tab `factions.baseregion` |
| [`/f sethome`](features/homes-and-warps.md) | — | `0..1` | member | Faction `SETHOME` · tab `factions.sethome` |
| [`/f setpaypal`](features/faction-payout-contact.md) | — | `1..1` | member | Faction `PAYPAL_SET` · tab `factions.setpaypal` |
| [`/f settings`](features/flight-and-player-settings.md) | — | `0..0` | player | Bukkit `factions.settings` |
| [`/f setwarp`](features/homes-and-warps.md) | `sw` | `1..2` | member | Faction `SETWARP` · tab `factions.setwarp` |
| [`/f shield`](features/base-regions-and-shields.md) | — | `0..0` | member | Faction `SHIELDS` · tab `factions.shields` |
| [`/f shop`](features/faction-shop.md) | — | `0..0` | member | Bukkit `factions.shop` |
| [`/f show`](features/faction-profiles.md) | `who` | `0..1` | any | Bukkit `factions.show` |
| [`/f showclaims`](features/land-claims-and-power.md) | `showclaim` | `0..0` | member | Bukkit `factions.showclaims` |
| [`/f showinvites`](features/invitations-and-bans.md) | — | `0..0` | member | Bukkit `factions.showinvites` |
| [`/f sotw`](features/raid-timers-and-grace.md) | `release`, `releasing` | `0..0` | player | Bukkit `factions.lockspawners` |
| [`/f spawner`](features/flight-and-player-settings.md) | `spawners` | `0..0` | member | Bukkit `factions.monitorspawners` |
| [`/f status`](features/faction-profiles.md) | `s` | `0..0` | member | Bukkit `factions.status` |
| [`/f strikes give`](features/faction-strikes.md) | — | `2..*` | any | Bukkit `factions.strikesadd` |
| [`/f strikes info`](features/faction-strikes.md) | — | `0..1` | player | Bukkit `factions.strikes` |
| [`/f strikes`](features/faction-strikes.md) | `strike` | `0..0` | player | Bukkit `factions.strikes` |
| [`/f stuck`](features/homes-and-warps.md) | — | `0..0` | member | Bukkit `factions.stuck` |
| [`/f tac`](features/faction-chat-and-rules.md) | `togglealliancechat`, `ac` | `0..0` | member | Bukkit `factions.togglealliancechat` |
| [`/f tag`](features/faction-profiles.md) | `rename` | `1..1` | member | Faction `TAG` · tab `factions.tag` |
| [`/f tasks`](features/duties.md) | — | `0..*` | member | Bukkit `factions.tasks` |
| [`/f title`](features/faction-profiles.md) | — | `1..2` | member | Bukkit `factions.title` |
| [`/f tnt add`](features/tnt-vault.md) | `a` | `2..2` | any | Bukkit `factions.tnt.admin` |
| [`/f tnt balance`](features/tnt-vault.md) | `bal`, `b` | `0..0` | member | Bukkit `factions.tntfill` |
| [`/f tnt deposit`](features/tnt-vault.md) | `d` | `1..1` | member | Faction `TNT_DEPOSIT` · tab `factions.tntfill` |
| [`/f tnt fill`](features/tnt-fill.md) | — | `2..2` | member | Faction `TNT_FILL` · tab `factions.tntfill` |
| [`/f tnt menu`](features/tnt-fill.md) | — | `0..0` | member | Faction `TNT_FILL` · tab `factions.tntfill` |
| [`/f tnt remove`](features/tnt-vault.md) | `r` | `2..2` | any | Bukkit `factions.tnt.admin` |
| [`/f tnt withdraw`](features/tnt-vault.md) | `w` | `1..1` | member | Faction `TNT_WITHDRAW` · tab `factions.vault` |
| [`/f tnt`](features/tnt-vault.md) | — | `0..0` | member | Bukkit `factions.tntfill` |
| [`/f top`](features/faction-top.md) | — | `0..*` | any | Bukkit `factions.top` |
| [`/f truce`](features/diplomacy.md) | — | `1..1` | member | Bukkit `factions.relation` · moderator |
| [`/f tt`](features/flight-and-player-settings.md) | — | `0..0` | any | Bukkit `factions.territorytitles` |
| [`/f unban`](features/invitations-and-bans.md) | — | `1..1` | member | Faction `BAN` · tab `factions.ban` |
| [`/f unclaim`](features/land-claims-and-power.md) | `declaim` | `0..2` | member | Faction `UNCLAIM` · tab `factions.unclaim` |
| [`/f unclaimall`](features/land-claims-and-power.md) | `declaimall` | `0..1` | member | Faction `UNCLAIM` · tab `factions.unclaimall` |
| [`/f unignore`](features/faction-chat-and-rules.md) | — | `1..1` | member | Bukkit `factions.unignore` |
| [`/f upgrades`](features/faction-upgrades.md) | `upgrade` | `0..0` | member | Faction `UPGRADES` · tab `factions.upgrades` |
| [`/f vault`](features/faction-chest-and-vaults.md) | — | `0..0` | member | Faction `VAULT` · tab `factions.vault` |
| [`/f version`](features/staff-commands.md) | `ver` | `0..0` | any | Bukkit `factions.version` |
| [`/f wand claim`](features/staff-commands.md) | — | `1..1` | any | Bukkit `factions.bypass` |
| [`/f wand give`](features/staff-commands.md) | — | `0..1` | any | Bukkit `factions.bypass` |
| [`/f wand`](features/staff-commands.md) | `wands` | `0..0` | player | Bukkit `factions.bypass` |
| [`/f warp`](features/homes-and-warps.md) | `warps` | `0..2` | member | Faction `WARP` · tab `factions.warp` |
| [`/f warunclaimall`](features/staff-commands.md) | `wardeclaimall` | `0..1` | any | Bukkit `factions.managewarzone` |
| [`/f wild`](features/homes-and-warps.md) | — | `0..0` | player | Bukkit `factions.wildteleport` |

<!-- end inventory -->
