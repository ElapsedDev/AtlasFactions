# Permissions

Look up the [command](commands.md) first. A **Bukkit** route checks the player's node, such as `factions.menu`, and any required rank. A **Faction** route checks the [faction action](features/ranks-and-permissions.md) in place of the player's node. The registered node still controls tab completion and console access where supported. Opening a menu leaves the destination checks in place.

## Common setups

- **Regular player.** The bundled `factions.kit.fullplayer` defaults to true and includes `factions.kit.halfplayer`. Check inherited permissions before adding individual grants.
- **Staff.** Start with the exact nodes for the [commands](commands.md) they need. For example, `factions.health` grants access to diagnostics. Review kit inheritance before granting `factions.kit.mod` or `factions.kit.admin`. The descriptor maps `factions.*` to the admin kit.
- **API access.** Both `factions.api` and `factions.api.hooks` default to false. Give a trusted non-alt leader the first for read access and both for webhook management. [Revoke existing keys](gateway.md#approve-a-key) separately when access ends.
- **Public web chat.** `factions.webchat.server` defaults to false. See [AtlasWeb controls and chat](gateway.md#optional-atlasweb-controls-and-chat) for the other requirements.

## Reading the index

The index combines the shipped `plugin.yml`, its child grants, the Java permission enum, route requirements, direct permission checks and menu settings. **Default** shows an explicit Bukkit default, “implicit” for a declared node with no default specified, or “—” for no standalone declaration. **Granted by** lists direct parents. Follow each parent to see inherited grants. A permission provider can change effective access.

**Source** distinguishes where the name occurs. The label `route` means a command registers the node. Check the command index for how it is used. For example, `factions.corners.view` controls staff lore in the corners menu by default. Change it with `corner-settings.permission` in `menus.yml`. The direct check for `factions.fly.bypassnearbyenemycheck` bypasses nearby enemy detection.

The descriptor spells `factoions.shields.admin` differently from the command node `factions.shields.admin`. They are distinct strings. Use the command node when assigning that permission.

<!-- inventory -->

## A–C

| Permission | Default | Granted by | Source |
| --- | --- | --- | --- |
| `factions.*` | implicit | — | descriptor |
| `factions.achievements` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.activity` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.admin` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.admin.any` | implicit | `factions.kit.mod` | descriptor, child, enum |
| `factions.ahome` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.alert` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.alerts` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.alerts.settings` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.alts` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.announce` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.api` | false | — | descriptor, enum, route |
| `factions.api.hooks` | false | — | descriptor, enum |
| `factions.applications` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.apply` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.attendance` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.attendance.team` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.audit` | — | — | enum, route |
| `factions.autoclaim` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.autoleavebypass` | implicit | — | descriptor, enum |
| `factions.ban` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.bank` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.bank.admin` | implicit | — | descriptor, enum, route |
| `factions.banner` | implicit | `factions.kit.halfplayer` | descriptor, child |
| `factions.baseregion` | — | — | enum, route |
| `factions.bypass` | implicit | `factions.kit.halfmod` | descriptor, child, enum, route |
| `factions.chat` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.chatspy` | implicit | `factions.kit.halfmod` | descriptor, child, enum, route |
| `factions.check` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.check.buffers` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.check.walls` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.checkpoint` | implicit | `factions.kit.halfplayer` | descriptor, child |
| `factions.checks` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.checks.top` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.chest` | implicit | — | descriptor, enum, route |
| `factions.claim` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.claim.line` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.claim.radius` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.claimat` | implicit | — | descriptor, enum, route |
| `factions.coleader` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.coleader.any` | — | — | enum |
| `factions.config` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.contributions` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.convert` | implicit | `factions.kit.admin` | descriptor, child |
| `factions.coords` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.corner` | — | — | enum, route |
| `factions.corners.view` | — | — | menu |
| `factions.create` | implicit | `factions.kit.fullplayer` | descriptor, child, enum, route |

## D–H

| Permission | Default | Granted by | Source |
| --- | --- | --- | --- |
| `factions.defaultrank` | — | — | enum, route |
| `factions.defense` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.deinvite` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.delhome` | — | — | enum |
| `factions.description` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.disband` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.disband.any` | implicit | `factions.kit.mod` | descriptor, child, enum |
| `factions.discord` | — | — | enum |
| `factions.disguise` | — | — | enum |
| `factions.dontlosepoweroffline` | implicit | — | descriptor |
| `factions.drain` | — | — | enum, route |
| `factions.exp` | — | — | enum |
| `factions.exp.admin` | implicit | — | descriptor, enum, route |
| `factoions.shields.admin` | implicit | — | descriptor |
| `factions.fly` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.fly.ally` | — | — | enum, direct |
| `factions.fly.bypassnearbyenemycheck` | — | — | direct |
| `factions.fly.enemy` | — | — | enum, direct |
| `factions.fly.neutral` | — | — | enum, direct |
| `factions.fly.safezone` | — | — | enum, direct |
| `factions.fly.truce` | — | — | enum, direct |
| `factions.fly.warzone` | — | — | enum, direct |
| `factions.fly.wilderness` | — | — | enum, direct |
| `factions.focus` | implicit | — | descriptor, enum, route |
| `factions.getvault` | implicit | `factions.kit.halfplayer` | descriptor, child |
| `factions.grace` | — | — | enum, route |
| `factions.health` | op | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.help` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.home` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.homes.bypass` | implicit | — | descriptor |

## I–O

| Permission | Default | Granted by | Source |
| --- | --- | --- | --- |
| `factions.ignore` | — | — | enum, route |
| `factions.inspect` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.inventorysee` | — | — | enum, route |
| `factions.invite` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.join` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.join.any` | implicit | `factions.kit.mod` | descriptor, child, enum |
| `factions.join.others` | implicit | `factions.kit.mod` | descriptor, child, enum |
| `factions.kick` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.kick.any` | implicit | `factions.kit.halfmod` | descriptor, child, enum |
| `factions.killholos` | implicit | — | descriptor |
| `factions.kit.admin` | implicit | `factions.*` | descriptor, child |
| `factions.kit.fullplayer` | true | `factions.kit.halfmod` | descriptor, child |
| `factions.kit.halfmod` | implicit | `factions.kit.mod` | descriptor, child |
| `factions.kit.halfplayer` | implicit | `factions.kit.fullplayer` | descriptor, child |
| `factions.kit.mod` | implicit | `factions.kit.admin` | descriptor, child |
| `factions.leave` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.levels` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.lff` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.link` | false | — | descriptor, enum, route |
| `factions.list` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.lock` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.lockspawners` | — | — | enum, route |
| `factions.manageperms` | — | `factions.kit.fullplayer` | child |
| `factions.managesafezone` | implicit | `factions.kit.halfmod` | descriptor, child, enum, route |
| `factions.managewarzone` | implicit | `factions.kit.halfmod` | descriptor, child, enum, route |
| `factions.map` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.mapheight` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.menu` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.mission` | — | — | enum |
| `factions.mod` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.mod.any` | implicit | `factions.kit.mod` | descriptor, child, enum |
| `factions.modifypower` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.money.*` | implicit | `factions.kit.mod` | descriptor, child |
| `factions.money.balance` | implicit | `factions.money.kit.standard` | descriptor, child |
| `factions.money.balance.any` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.deposit` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.f2f` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.f2p` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.kit.standard` | implicit | `factions.kit.halfplayer`, `factions.money.*` | descriptor, child |
| `factions.money.p2f` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.withdraw` | implicit | `factions.money.kit.standard`, `factions.money.*` | descriptor, child |
| `factions.money.withdraw.any` | implicit | `factions.money.*` | descriptor, child, enum |
| `factions.monitorlogins` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.monitorspawners` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.near` | implicit | `factions.kit.fullplayer` | descriptor, child, enum, route |
| `factions.noboom` | implicit | `factions.kit.halfplayer` | descriptor, child |
| `factions.open` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.owner` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.ownerlist` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.ownershipbypass` | implicit | `factions.kit.halfmod` | descriptor, child, enum |

## P–R

| Permission | Default | Granted by | Source |
| --- | --- | --- | --- |
| `factions.panic` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.particle` | implicit | — | descriptor |
| `factions.particles` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.paypal` | implicit | `factions.kit.fullplayer` | descriptor, child |
| `factions.paypal.viewall` | implicit | — | descriptor |
| `factions.perks` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.perks.manage` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.permissions` | — | `factions.kit.halfplayer` | child, enum, route |
| `factions.ping` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.points` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.points.manage` | — | — | enum, route |
| `factions.power` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.power.any` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.powerboost` | implicit | `factions.kit.mod` | descriptor, child, enum, route |
| `factions.profile` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.promote` | — | `factions.kit.halfplayer` | child, enum, route |
| `factions.quests` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.raidclaim` | — | — | enum, route |
| `factions.raids` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.raidtimer` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.rally` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.rally.clear` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.rally.set` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.recruit` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.recruit.admin` | op | — | descriptor, enum, route |
| `factions.recruit.manage` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.relation` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.reload` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.reserve` | — | — | enum, route |
| `factions.roster` | — | — | enum, route |
| `factions.rules` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |

## S–Z

| Permission | Default | Granted by | Source |
| --- | --- | --- | --- |
| `factions.save` | implicit | `factions.kit.admin` | descriptor, child, enum, route |
| `factions.scoreboard` | implicit | `factions.kit.halfplayer` | descriptor, child |
| `factions.seechunk` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.sethome` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.sethome.any` | implicit | `factions.kit.mod` | descriptor, child |
| `factions.setmaxvault` | implicit | — | descriptor |
| `factions.setmaxvaults` | — | `factions.kit.admin` | child |
| `factions.setpaypal` | implicit | — | descriptor, enum, route |
| `factions.setpeaceful` | implicit | `factions.kit.mod` | descriptor, child |
| `factions.setpermanent` | implicit | `factions.kit.mod` | descriptor, child, enum, route |
| `factions.setpermanentpower` | implicit | `factions.kit.mod` | descriptor, child, enum, route |
| `factions.settings` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.setwarp` | implicit | `factions.kit.fullplayer`, `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.shields` | — | — | enum, route |
| `factions.shields.admin` | — | — | enum, route |
| `factions.shop` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.show` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.show.bypassexempt` | implicit | `factions.kit.halfmod` | descriptor, child, direct |
| `factions.showclaims` | implicit | — | descriptor, enum, route |
| `factions.showinvites` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.status` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.stealth` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.strikes` | — | `factions.kit.halfplayer` | child, enum, route |
| `factions.strikesadd` | implicit | — | descriptor, enum, route |
| `factions.stuck` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.tag` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.tasks` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.tasks.manage` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.territorytitles` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.title` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.title.color` | implicit | `factions.kit.fullplayer` | descriptor, child, enum |
| `factions.tnt` | implicit | `factions.kit.halfplayer` | descriptor, child, enum |
| `factions.tnt.admin` | implicit | — | descriptor, enum, route |
| `factions.tntfill` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.togglealliancechat` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.top` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.tpbanner` | implicit | — | descriptor |
| `factions.unclaim` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.unclaimall` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.unignore` | — | — | enum, route |
| `factions.upgrades` | implicit | — | descriptor, enum, route |
| `factions.vault` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.version` | implicit | `factions.kit.halfplayer` | descriptor, child, enum, route |
| `factions.warp` | implicit | `factions.kit.fullplayer` | descriptor, child, enum, route |
| `factions.webchat.server` | false | — | descriptor, enum |
| `factions.wildteleport` | — | — | enum, route |

<!-- end inventory -->
