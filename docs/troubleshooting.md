# Troubleshooting

Start with `f health` in the server console. Save the first startup error and the versions of Minecraft, Java and AtlasFactions. Remove private URLs, keys, player identifiers and sensitive paths before sharing logs.

## Plugin missing or disabled

- **Unsupported class version.** Check the Java executable selected in the hosting panel and the [build target](install.md). The JDK used to compile a JAR can differ from the server runtime.
- **No compatible adapter.** Check the exact server revision. Legacy has three specific NMS adapters. A compatible Minecraft version alone does not establish fork support.
- **Duplicate plugin.** Keep a single distribution in `plugins/`. Bukkit registers the name `Factions`. Start the optional gateway separately.
- **Missing integration.** Compare the installed plugins and build profile against [the adapter list](integrations.md). A missing optional provider can disable one feature while factions continue working.

## A player cannot use a command

Try the [command](commands.md) directly as that player. Check faction membership, the [Bukkit node or faction action](permissions.md) listed for the route, any rank requirement and world or territory restrictions. Check the feature switch in `factions.yml`. Test again after a successful reload. Operator bypass can hide a misconfiguration.

For a missing `/f quests` or `/f levels` shortcut, check `progression.enabled` first. For missing statistics check `member-stats.enabled`, the metric list and the selected period. Changing the season ID resets the visible totals.

## A reload appears to do nothing

Read the file name and path reported by the console. Check indentation, duplicate sections and quoted numbers or booleans. Compare the edited section to the [bundled defaults](configuration.md). Upgraded servers may have older copies of values in `config.yml`. Gameplay and menus use their own category files. Correct the error, reload and reopen any menu.

## Data fails to load

Stop the server and preserve a separate copy of the whole data directory, including backups and logs. Inspect the first error and [storage recovery rules](storage.md). Avoid deleting a failed store or combining files from different snapshots. Test a complete known-good backup on an isolated server before restoring production.

## Gateway is offline

Confirm both processes are running, the gateway key file matches and the configured URL is reachable **from the Minecraft container**. Loopback only works within a shared network namespace. Check [panel networking](gateway.md#pterodactyl), the clock and `/f api`. Use the [HTTP status guide](gateway-client.md) for client failures. Keep tokens out of issue reports.
