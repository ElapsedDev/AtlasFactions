# Atlas Factions handbook

[New player walkthrough](players.md) · [Visual showcase](showcase.md) · [Server setup](install.md) · [Feature toggles](feature-toggles.md) · [Commands](commands.md) · [Permissions](permissions.md)

Choose a guide to see its in-game controls, commands, permissions and settings. The [screenshots](showcase.md) use sample factions on Paper 1.21.4, with optional features enabled where needed. The walkthrough below uses the bundled rules. [Download the printable handbook](AtlasFactions-Feature-Guide.pdf)

## Feature directory

| Area | Modules |
| --- | --- |
| Faction life | [Faction dashboard](features/faction-dashboard.md) · [Duties and attendance](features/duties.md) · [Faction profiles](features/faction-profiles.md) · [Recruitment](features/recruitment.md) · [Faction roster](features/faction-roster.md) · [Invitations and bans](features/invitations-and-bans.md) · [Alternate accounts](features/alternate-accounts.md) · [Ranks and permissions](features/ranks-and-permissions.md) · [Diplomacy](features/diplomacy.md) · [Faction chat and rules](features/faction-chat-and-rules.md) |
| Territory and travel | [Land claims and power](features/land-claims-and-power.md) · [Territory map and corners](features/territory-map-and-corners.md) · [Homes and warps](features/homes-and-warps.md) · [Flight and player settings](features/flight-and-player-settings.md) |
| Raiding and defense | [Base regions and shields](features/base-regions-and-shields.md) · [Wall and buffer checks](features/defense-checks.md) · [Alerts and rally points](features/coordination.md) · [Raid claims](features/raid-claims.md) · [Raid timers and grace](features/raid-timers-and-grace.md) · [TNT vault](features/tnt-vault.md) · [TNT Fill](features/tnt-fill.md) |
| Storage and progression | [Faction chest and vaults](features/faction-chest-and-vaults.md) · [Faction bank](features/faction-bank.md) · [Experience vault](features/experience-vault.md) · [Faction points](features/faction-points.md) · [Faction Shop](features/faction-shop.md) · [Faction upgrades](features/faction-upgrades.md) · [Levels, quests, achievements and perks](features/faction-progression.md) · [Faction missions](features/faction-missions.md) · [Faction Top](features/faction-top.md) |
| Administration and compatibility | [Faction logs and inspection](features/faction-logs-and-inspection.md) · [Faction strikes](features/faction-strikes.md) · [Staff commands](features/staff-commands.md) · [Faction payout contact](features/faction-payout-contact.md) · [Faction Disguise](features/faction-disguise.md) |

## Your first faction

Stand in the chunk you want to call home. The example below uses `Ember` as the faction tag. Replace `<player>` with your teammate's Minecraft name.

| Who | Command | What happens |
| --- | --- | --- |
| Founder | `/f create Ember` | Creates the faction and makes you its leader. |
| Founder | `/f roster add <player>` then `/f invite <player>` | Adds your teammate to the roster and sends an invitation. The default rules require a roster spot outside grace time. |
| Teammate | `/f join Ember` | Accepts the invitation and joins your faction. |
| Founder | `/f map`, then `/f claim` | Shows nearby territory, then claims the chunk you stand in if your faction has the power and permission to take it. |
| Founder | `/f sethome` | Sets a return point. Members can use `/f home` to get back. |

## Running a server

Choose a build for your server, then decide how recruiting, diplomacy, and rewards should work. These settings make the biggest difference on a fresh installation.

### Install and check

Build with JDK 21 and the included Gradle wrapper. Use `./gradlew verifyModernArtifact` for the Modern target starting at 1.17.1. Use `./gradlew verifyLegacyArtifact` for Spigot 1.8.8, 1.12.2, or 1.16.5 after installing all three matching BuildTools artifacts locally.

Stop the server, back up `plugins/Factions/`, and put one distribution JAR from `build/libs/` in `plugins/`. On startup, run `f health` in the console to see which storage and integrations loaded. Verify your exact server build before opening it to players.

### Choose your rules

| Setting | Where to change it |
| --- | --- |
| Allies and truces | In `factions.yml`, raise `faction-settings.max-relations.ally` and `truce` above their default of zero to allow those relationships. |
| Commands and leaderboard | In `factions.yml`, use `commands` to toggle features such as flight, warps, and shields. Use `factiontop-settings` to set block and spawner values. |
| Menus and rewards | In `menus.yml`, set shop prices, mission rewards, and upgrade levels. Some bundled rewards call other plugins. Replace those commands with rewards your server can deliver. |
| Messages and storage | Edit player-facing text in `messages.yml`. The default `config.yml` selects local JSON storage. Back up the full `plugins/Factions/` directory to keep faction data and settings together. |

### Optional plugins

The default build includes adapters for Vault economy and permissions, LuckPerms 5, PlaceholderAPI 2, WorldGuard 7 and [EssentialsX 2](integrations.md#essentialsx). Install each plugin separately. Cash transfers also require a compatible economy provider.

The extended build adds adapters for WorldGuard 6, CombatTagPlus, CoreProtect, PrinterMode and three spawner plugins. Builders supply the matching APIs separately. See the [adapter list](integrations.md) and [build instructions](dependencies.md).
