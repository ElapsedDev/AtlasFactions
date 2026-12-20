# Install or upgrade

## Choose one plugin

| Server target | Plugin from `build/libs/` | Bytecode |
| --- | --- | --- |
| Spigot or Paper 1.17.1+ | `AtlasFactions-Modern-<version>.jar` | Java 17 |
| Spigot 1.8.8, 1.12.2 or 1.16.5 | `AtlasFactions-Legacy-<version>.jar` | Java 8 |

For **Paper 26.4.1**, use the Modern JAR and run the server on Java 25. Build the plugin
with JDK 21 as usual. Existing base selections and claims use the same JSON files.

Use a Java runtime that meets both your server's requirements and the plugin's bytecode level. The Modern build includes a Folia scheduling layer. Check the [compatibility policy](compatibility.md) before testing a particular server revision. Current builds still need live certification on each target.

If you already have the correct JAR, skip the build. [AtlasGateway](gateway.md) runs separately and is optional.

## Build from source

Use JDK 21 and run the Gradle wrapper from the repository root. On Windows use `gradlew.bat`. The first build downloads public dependencies.

```sh
./gradlew verifyModernArtifact
```

For Legacy, first install **all three** [Spigot BuildTools inputs](dependencies.md), then run `./gradlew verifyLegacyArtifact`. The public profile includes adapters for Vault, LuckPerms 5, PlaceholderAPI 2, WorldGuard 7 and EssentialsX 2. Consult [integrations](integrations.md) for the optional local profile and the corresponding runtime plugins.

## First start

1. Stop the Minecraft server. If `plugins/Factions/` already exists, read the upgrade procedure below first.
2. Upload one distribution JAR to `plugins/` using the file manager. Check for other JARs registering the same plugin name, `Factions`.
3. Start Minecraft. Run `f health` in the console without a slash. Confirm that the intended platform and storage loaded. Missing optional plugins are expected on a clean server.
4. Review the [four YAML files](configuration.md) in `plugins/Factions/`. The default JSON storage works without a separate database.
5. Use a regular player account to run `/f help` and [create a test faction](players.md) on a test map. Stop cleanly and restart. Confirm the faction and its claims survived.

## Upgrade and rollback

1. Record the server, Java and plugin versions. Stop the server cleanly, then copy the entire `plugins/Factions/` directory, the installed JAR and a matching world backup to a private location. Retain any custom integration settings.
2. Review the [release checks](release.md) and [storage format](storage.md). Try the upgrade on a private copy with outbound integrations disabled. Leave the original data intact.
3. Replace the previous JAR. Start the test server, inspect `f health`, then check roles, claims, balances and menu settings. Compare [imported settings](configuration.md#existing-installations) with your backup and repeat the restart check.
4. Schedule the production change while players are offline. If validation fails, stop the server and restore the matching JAR, data and worlds together. Keep a separate copy of the failed state for diagnosis.

If you run AtlasGateway, [update the gateway first](gateway.md) and protect its database and key backups separately.
