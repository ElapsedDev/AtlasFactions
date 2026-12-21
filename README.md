# ![AtlasFactions crest](docs/public/crest.svg) AtlasFactions

**Free, open-source factions for Minecraft.** Claim territory, defend your base and compete for Faction Top on Spigot or Paper. Factions are saved locally in JSON files.

[![Install plugin](docs/assets/install.svg)](docs/install.md) [![Documentation](docs/assets/documentation.svg)](https://elapseddev.github.io/AtlasFactions/) [![Explore features](docs/assets/features.svg)](docs/features.md)

[![Explore the visual showcase · Pixel art of the AtlasFactions hall at dusk](docs/assets/showcase/hall.svg)](docs/showcase.md)

[![Verify](https://github.com/ElapsedDev/AtlasFactions/actions/workflows/verify.yml/badge.svg)](https://github.com/ElapsedDev/AtlasFactions/actions/workflows/verify.yml)
[![Source version](https://img.shields.io/badge/source-1.6.9.5--U0.5.2--b198-ea580c)](build.gradle)
[![License](https://img.shields.io/badge/license-GPLv3-404040)](LICENSE)
[![Build JDK](https://img.shields.io/badge/build_JDK-21-404040)](docs/build-system.md)
[![Server builds](https://img.shields.io/badge/distributions-Legacy_%C2%B7_Modern-404040)](docs/compatibility.md)

## Guides

[Wiki](docs/README.md) · [Player guide](docs/players.md) · [Server setup](docs/install.md) · [Commands](docs/commands.md) · [Permissions](docs/permissions.md) · [Developer guide](docs/developers.md)

- **Recruit and organize.** [Find players and review applications](docs/features/recruitment.md) with `/f lff` and `/f recruit`. Manage [rosters](docs/features/faction-roster.md), invitations and ranks. Open [`/f menu`](docs/features/faction-dashboard.md) to compare activity and contributions.
- **Run a shift.** [Assign duties and track attendance](docs/features/duties.md) with `/f tasks` and `/f attendance`. Rotate wall checks, review work and see weekly results.
- **Defend a base.** [Claim chunks](docs/features/land-claims-and-power.md), track [wall and buffer checks](docs/features/defense-checks.md), send alerts and [rally your team](docs/features/coordination.md).
- **Compete.** Spend points in the [shop](docs/features/faction-shop.md), enable [levels, quests, achievements and perks](docs/features/faction-progression.md), review [raid reports](docs/features/raid-timers-and-grace.md#raid-reports) and compare [Faction Top standings](docs/features/faction-top.md#historical-standings).

[Browse every feature](docs/features.md) · [Shop layout diagram](docs/features/menus/shop-layout.png) · [TNT Fill layout diagram](docs/features/menus/tnt-fill-layout.png) · [Printable handbook](docs/AtlasFactions-Feature-Guide.pdf)

## Visual showcase

Follow Ember from a wall check to its first achievement and perk. These in-game screenshots use sample factions on Paper 1.21.4 with [progression](docs/features/faction-progression.md) enabled and shorter check cooldowns for the reward examples.

| Faction dashboard · `/f menu` | Faction Top · `/f top` |
| :---: | :---: |
| [![Ember's online count and faction points](docs/assets/showcase/dashboard.png)](docs/showcase.md#faction-dashboard) | [![Ember's chat tooltip showing current and potential value](docs/assets/showcase/top.png)](docs/showcase.md#faction-top) |
| **Wall checks** · `/f defense` | **Daily quests** · `/f quests` |
| [![Rowan's last wall check and the next deadline](docs/assets/showcase/defense.png)](docs/showcase.md#wall-checks) | [![One of three checks completed for Wall watch](docs/assets/showcase/quests.png)](docs/showcase.md#daily-quests) |
| **Achievements** · `/f achievements` | **Faction perks** · `/f perks` |
| [![Sentinels Bronze earned after ten checks](docs/assets/gameplay/achievements.png)](docs/showcase.md#achievements) | [![Watchtower ready to activate in Ember's first slot](docs/assets/gameplay/perks.png)](docs/showcase.md#faction-perks) |

[Follow the patrol and raid in the wiki →](https://elapseddev.github.io/AtlasFactions/showcase.html)

## Build and install

Use JDK 21 and the included wrapper (`gradlew.bat` on Windows). Start with the Modern build for a recent Spigot or Paper server.

```sh
./gradlew verifyModernArtifact
```

| Target | Build | Requirements |
| --- | --- | --- |
| Modern · Spigot/Paper 1.17.1+ | `./gradlew verifyModernArtifact` | Public Maven dependencies |
| Legacy · Spigot 1.8.8, 1.12.2 or 1.16.5 | `./gradlew verifyLegacyArtifact` | [All three local Spigot builds](docs/dependencies.md) |
| Optional AtlasGateway | `./gradlew :gateway:build` | Separate Java 17+ process |

These are build targets. Check [compatibility and Folia requirements](docs/compatibility.md) and test your exact server build before opening a map.

1. Stop the server and back up `plugins/Factions/`. Copy **one** AtlasFactions plugin JAR from `build/libs/` into `plugins/`. Remove conflicting copies of `Factions`.
2. Start the server and run `f health` in the console. Check the adapter and storage status.
3. Run `/f help` in game. Try `/f create Ember`, `/f map` and `/f claim` on available land.
4. Choose [which features to enable](docs/feature-toggles.md), then customize [gameplay](docs/configuration.md), [menus](docs/menus.md) and [integrations](docs/integrations.md).

## AtlasGateway

Connect a website or bot to [the HTTP API](docs/gateway.md#http-api) or send [webhook notifications](docs/gateway.md#discord-and-developer-notifications) for events such as wall checks. Faction leaders create their own keys and approve them in game. The gateway is optional and disabled by default. [Panel setup](docs/gateway.md#pterodactyl) works through the file manager.

## Contributing

Run `./gradlew checkModern` for the public build checks. For the wiki, use Node.js 22, run `npm ci --ignore-scripts` and start `npm run docs:dev`. Run `npm run docs:check` before submitting documentation changes.

[Contributing](docs/contributing.md) · [Testing](docs/testing.md) · [Architecture](docs/architecture.md) · [Release checks](docs/release.md) · [Changelog](CHANGELOG.md)

## License and credits

AtlasFactions carries forward work from MassiveCraft Factions, FactionsUUID and SavageFactions. The community source release uses the [GNU General Public License v3](LICENSE). Preserve the project and [third-party notices](notices/README.md) when distributing copies.
