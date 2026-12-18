# Atlas Factions

Atlas Factions is a free, open-source Minecraft server plugin. Start a faction with friends, claim a base chunk by chunk, and compete with rival factions for a place on `/f top`. One server can run the core game using the built-in JSON storage.

[Read the feature guide](docs/features.md) · [Download the printable guide](docs/AtlasFactions-Feature-Guide.pdf)

## Feature modules

Start with [Faction roster](docs/features/faction-roster.md) to recruit your team, [TNT Fill](docs/features/tnt-fill.md) to supply dispensers, or [Faction Shop](docs/features/faction-shop.md) to set up point rewards. Each module below has its own reference page. Faction Disguise is documented as retired.

| Area | Modules |
| --- | --- |
| Faction life | [Faction dashboard](docs/features/faction-dashboard.md) · [Faction profiles](docs/features/faction-profiles.md) · [Faction roster](docs/features/faction-roster.md) · [Invitations and bans](docs/features/invitations-and-bans.md) · [Alternate accounts](docs/features/alternate-accounts.md) · [Ranks and permissions](docs/features/ranks-and-permissions.md) · [Diplomacy](docs/features/diplomacy.md) · [Faction chat and rules](docs/features/faction-chat-and-rules.md) |
| Territory and travel | [Land claims and power](docs/features/land-claims-and-power.md) · [Territory map and corners](docs/features/territory-map-and-corners.md) · [Homes and warps](docs/features/homes-and-warps.md) · [Flight and player settings](docs/features/flight-and-player-settings.md) |
| Raiding and defense | [Base regions and shields](docs/features/base-regions-and-shields.md) · [Wall and buffer checks](docs/features/defense-checks.md) · [Alerts and rally points](docs/features/coordination.md) · [Raid claims](docs/features/raid-claims.md) · [Raid timers and grace](docs/features/raid-timers-and-grace.md) · [TNT vault](docs/features/tnt-vault.md) · [TNT Fill](docs/features/tnt-fill.md) |
| Storage and progression | [Faction chest and vaults](docs/features/faction-chest-and-vaults.md) · [Faction bank](docs/features/faction-bank.md) · [Experience vault](docs/features/experience-vault.md) · [Faction points](docs/features/faction-points.md) · [Faction Shop](docs/features/faction-shop.md) · [Faction upgrades](docs/features/faction-upgrades.md) · [Levels and quests](docs/features/faction-progression.md) · [Faction missions](docs/features/faction-missions.md) · [Faction Top](docs/features/faction-top.md) |
| Administration and compatibility | [Faction logs and inspection](docs/features/faction-logs-and-inspection.md) · [Faction strikes](docs/features/faction-strikes.md) · [Staff commands](docs/features/staff-commands.md) · [Faction payout contact](docs/features/faction-payout-contact.md) · [Faction Disguise](docs/features/faction-disguise.md) |

## Optional API and notifications

[Set up AtlasGateway](docs/gateway.md) to share Faction Top, defense status and contributions with your own
integrations. Faction leaders can approve keys and subscribe Discord channels or operator-approved services
to notifications. The gateway runs separately. Existing servers can leave it disabled.

## Build a plugin

Start with JDK 21 and the included Gradle wrapper. The first build needs internet access to the repositories in settings.gradle. Gradle selects the Java toolchains for each module.

| Server target | Build command | Extra build inputs |
| --- | --- | --- |
| Spigot/Paper 1.17.1 and newer targets, including version-specific Folia code | `./gradlew verifyModernArtifact` | Public Maven dependencies |
| Standalone AtlasGateway | `./gradlew :gateway:build` | Public Maven dependencies |
| Spigot 1.8.8, 1.12.2 or 1.16.5 | `./gradlew verifyLegacyArtifact` | All three exact Spigot implementations installed with BuildTools |

Use `gradlew.bat` on Windows. Run `./gradlew mockTest` for [local command, permission and gameplay tests](docs/testing.md#command-and-gameplay-tests). Run `./gradlew checkModern` to include unit, configuration and artifact checks. The existing GitHub Actions workflow runs `checkModern` on pushes and pull requests.

The shaded plugin appears in `build/libs/`. The current source candidate still needs live verification on each exact server build. [Build inputs](docs/dependencies.md) · [Compatibility](docs/compatibility.md) · [Release verification](docs/release.md)

## Start a server

1. Stop the server and back up any existing `plugins/Factions/` data.
2. Place one AtlasFactions distribution JAR in `plugins/`. Remove any other plugin providing the `Factions` plugin name.
3. Start the server. Check the startup log and run `f health` in the server console to see the selected adapter, storage and integrations.
4. In game, run `/f help`. Create a faction with `/f create <tag>`, then try `/f claim` and `/f map`.
5. Configure gameplay, menus and messages under `plugins/Factions/`. Back up that whole directory before moving servers or upgrading.

The default build includes the Vault permissions and economy adapters, LuckPerms 5, PlaceholderAPI 2 and WorldGuard 7. Eight more adapters can be compiled with separately supplied plugin APIs. [Integrations](docs/integrations.md)

## Development and license

[Architecture](docs/architecture.md) · [Configuration](docs/configuration.md) · [Tests](docs/testing.md) · [Changes](CHANGELOG.md)

Atlas Factions carries forward work from MassiveCraft Factions, FactionsUUID and SavageFactions. The community source release uses the GNU General Public License version 3. Retain the project and third-party notices when distributing copies. [License](LICENSE) · [Attributions](notices/README.md)
