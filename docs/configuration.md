# Configuration

Open `plugins/Factions/` after the first successful start. Back up the directory and
edit the file that owns the setting. Use spaces for indentation.

See [Feature toggles](feature-toggles.md) for defaults, dependencies and how to turn off commands, tracking, rewards and integrations.

| File | Ownership |
| --- | --- |
| `config.yml` | Plugin name, storage backend, and startup operations |
| `factions.yml` | General faction gameplay, commands, faction-top values, help, and text layouts |
| `menus.yml` | Complete menu-backed features and configured item definitions |
| `messages.yml` | Player-facing `TL` message overrides |

**Upgrading an existing server.** Review `commands.roster` and `commands.tnt-vault` in
`factions.yml` and `upgrade-settings.enabled` in `menus.yml` before updating. A saved
`false` now removes the roster requirement for joining, turns off the TNT vault or
stops upgrade purchases and passive effects respectively. New switches default to
`true`. Restart after changing startup command registration.

With [EssentialsX](integrations.md#essentialsx) installed, both profiles now load the adapter. Check
`anti-sethome.enabled` in `factions.yml` before starting the updated server. It defaults to
`true` and allows expired EssentialsX homes on another faction's land to be removed.

## Enable levels and quests

Merge these fields into the existing sections in `factions.yml` to turn on progression and
keep contribution rankings restricted to moderators and higher.

```yaml
# factions.yml
progression:
  enabled: true
  levels-enabled: true
  quests-enabled: true
member-stats:
  contributions-role: moderator
```

Run `/f reload`, check the console and reopen `/f menu`. Try `/f levels` and `/f quests`
with a regular faction member. See [quest definitions](features/faction-progression.md),
[dashboard customization](menus.md) and [diagnosing failed reloads](troubleshooting.md).
Keep the season ID stable to preserve the current season's totals.

## Enable achievements and perks

Keep `progression.enabled` on. Both features start off and can run independently. If you use
[AtlasGateway](gateway.md), update the gateway first so it recognizes the new events.
Merge these switches into the existing section. Keep the bundled lists or supply your own.

```yaml
# factions.yml > progression
achievements:
  enabled: true
perks:
  enabled: true
```

Run `/f reload` and check `/f achievements progress` and `/f perks` as a member.
With the [default rewards](features/faction-progression.md#perks), a leader can activate
Watchtower at level one. The first change starts a 24-hour cooldown, including for resets.
Review [backup and downgrade behavior](storage.md#downgrade-preservation) before switching versions.

## Bundled defaults

Compare your files to the [startup settings](https://github.com/ElapsedDev/AtlasFactions/blob/main/core/src/main/resources/config.yml),
[gameplay settings](https://github.com/ElapsedDev/AtlasFactions/blob/main/core/src/main/resources/factions.yml),
[menu layouts](https://github.com/ElapsedDev/AtlasFactions/blob/main/core/src/main/resources/menus.yml)
and [messages](https://github.com/ElapsedDev/AtlasFactions/blob/main/core/src/main/resources/messages.yml).
For an older build, use the files from its matching source revision.

## Fresh installations

The bundled `config.yml` contains only plugin-level settings. AtlasConfig copies the bundled
`factions.yml` and `menus.yml` into the plugin data directory during first startup. The message
catalog then fills missing `messages.yml` entries from the `TL` defaults.

Plugin contributors should continue to use `AtlasConfig`, `ItemLibrary` and `TL`. The category files share one configuration owner.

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

Defense checks use `member-stats.check-tracking` so the original activity metrics list remains
readable by earlier builds. If a preview configuration lists `wall-checks` or `buffer-checks` in
`member-stats.metrics`, the loader moves those choices to the separate setting. An existing `wall-checks` section
with both counters omitted and no tracking mode preserves the opt-out as `none`. Set
`check-tracking` to `auto` to restore the default behavior. Back up the
data directory before switching versions. Restore the matching help and menu files when
rolling back to avoid displaying shortcuts or placeholders from a newer version.

The stock manual help book gains a tenth page for coordination. Customized books are preserved.
Use unquoted YAML booleans and integers for defense and coordination options. Invalid types
prevent startup or keep the last working settings during reload.

## Reload and defaults

The [faction dashboard](features/faction-dashboard.md) uses `commands` and `member-stats` in
`factions.yml` for access and tracking. Its layouts, icons, ranking labels and button slots
live under `dashboard` in `menus.yml`.

[Wall and buffer checks](features/defense-checks.md) use `checks`, `wall-checks` and
`buffer-checks` in `factions.yml`. Edit `dashboard.checks` and `dashboard.stats` in `menus.yml`
for panel buttons, history and rankings.

[Alerts and rally points](features/coordination.md) use `coordination` in `factions.yml`.
Set roles, cooldowns, marker lifetimes and delivery options there. The preset list replaces
the bundled list in full. Edit `dashboard.defense` and `dashboard.alert-settings` in `menus.yml`
for the defense panel and personal notification controls.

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

## AtlasGateway

The optional `gateway` section in `config.yml` controls outbound synchronization. Store the
pairing key separately in `gateway.key` or supply `ATLAS_GATEWAY_KEY` to both processes.
See [gateway setup](gateway.md) for network settings, permissions and webhook configuration.
