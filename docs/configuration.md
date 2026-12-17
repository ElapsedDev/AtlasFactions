# Configuration

AtlasFactions uses four YAML files while retaining one configuration owner.

| File | Ownership |
| --- | --- |
| `config.yml` | Plugin name, storage backend, and startup operations |
| `factions.yml` | General faction gameplay, commands, faction-top values, help, and text layouts |
| `menus.yml` | Complete menu-backed features and configured item definitions |
| `messages.yml` | Player-facing `TL` message overrides |

Gameplay should continue to use `AtlasConfig`, `ItemLibrary`, or `TL`. The additional files do not
introduce additional manager singletons.

## Fresh installations

The bundled `config.yml` contains only plugin-level settings. AtlasConfig copies the bundled
`factions.yml` and `menus.yml` into the plugin data directory during first startup. The message
catalog then fills missing `messages.yml` entries from the `TL` defaults.

## Existing installations

When a category file does not exist but the server's existing `config.yml` contains its old
sections, AtlasConfig imports those server-owned values first and fills only missing values from
the new bundled category file. It does not delete or rewrite the old sections in `config.yml`.

After that first import, `factions.yml` and `menus.yml` are authoritative. Edit those files before
running `/f reload`. AtlasConfig overlays the successfully loaded category values onto Bukkit's
in-memory configuration for external compatibility; internal gameplay uses typed settings.

Keeping the old sections on upgraded servers provides a downgrade fallback for older AtlasFactions
builds. New builds do not keep the two copies synchronized because that would create competing
configuration sources.

## Reload and defaults

The [faction dashboard](features/faction-dashboard.md) uses `commands` and `member-stats` in
`factions.yml` for access and tracking. Its layouts, icons, ranking labels and button slots
live under `dashboard` in `menus.yml`.

- A successful reload publishes complete in-memory settings generations and then reconfigures
  affected scheduled work.
- A missing bundled setting is written to its owning category file without replacing neighboring
  server values.
- A malformed category file or failed typed adapter keeps the previous working in-memory settings
  and reports the file and path.
- ItemLibrary rebuilds from `menus.yml` and returns detached items.
- No configuration backup, history, or disk snapshot is created by this system.

## Adding settings

Add the default to the appropriate bundled YAML file. Typed hot-path values should use
`@ConfigValue` with `file = "factions.yml"` or `file = "menus.yml"`; plugin-level values keep the
default `config.yml`. If a new top-level section is introduced, add it to the matching AtlasConfig
category list so legacy import and the transitional in-memory view remain complete.

The damage listener applies its normal rules in every world. Servers that want a world-specific PvP exception can configure `worldsIgnorePvP` in `conf.json`. The old hard-coded Arenas exception has been removed.
