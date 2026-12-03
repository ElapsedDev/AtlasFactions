# Configured Tag Rendering

## Purpose

AtlasFactions resolves configured domain values from memory before a message is sent. The YAML file
is not read for each tag replacement. `TagResolver` is the one rendering entry point used by
commands, map tooltips, permission menus, and other gameplay presentation.

The implementation is divided internally by the context required to calculate a value:

- faction tags read the target faction and optionally the viewing player;
- player tags read the target `FPlayer`;
- general tags read server-wide values;
- rich tags build `AtlasMessage` lists with hover text and relation colors.

The category enums are internal implementation details. Gameplay callers do not select or combine
them directly.

## Placeholder formats

Three placeholder formats have separate owners:

| Format | Owner | Example |
| --- | --- | --- |
| `{...}` | `TagResolver` domain rendering | `{faction}`, `{power}`, `{online-list}` |
| `<...>` | `Refactor` call-site values | `<player>`, `<amount>`, `<time-left>` |
| `%...%` | selected PlaceholderAPI integration | `%player_name%` |

A caller first resolves AtlasFactions' plain `{...}` values, then optional `%...%` values, and then
expands a rich list tag when one is present. Rich list output remains an `AtlasMessage` until the
message dispatcher selects Legacy or Modern wire encoding.

## Supported faction tags

| Tags | Values |
| --- | --- |
| `{faction}`, `{faction-relation-color}`, `{header}` | target faction with viewer relation context |
| `{description}`, `{create-date}`, `{leader}`, `{joining}` | identity and membership details |
| `{power}`, `{maxPower}`, `{power-boost}`, `{chunks}`, `{warps}` | faction capacity and land details |
| `{online}`, `{offline}`, `{members}` | member counts |
| `{allies}`, `{enemies}`, `{truces}` | relation counts |
| `{shield}`, `{strikes}`, `{raidable}`, `{peaceful}` | protection and status values |
| `{world}`, `{x}`, `{y}`, `{z}` | faction home location |
| `{faction-balance}` | in-memory faction balance |
| `{faction-kills}`, `{faction-deaths}`, `{faction-bancount}` | faction statistics |
| `permanent` | legacy conditional marker retained without braces |

`{create-date}` represents faction age. A missing home produces the existing `n/a` output path, or
suppresses the entire configured line when `faction-settings.minimal-show` is enabled. Relation-aware
names use the viewing player when one exists and neutral output for console rendering.
`{shield}` is a plain status value; hover lists are reserved for the rich list tags below.

The historical `{time-left}`, `{land-value}`, and `{land-refund}` declarations had no value
implementation and are not supported domain tags. Features that need a local time or value continue
to supply it with a `<...>` `Refactor` at the call site.

## Supported player and general tags

Player tags are `{group}`, `{lastSeen}`, `{balance}`, `{player-power}`, `{player-maxpower}`,
`{player-kills}`, `{player-deaths}`, and `{name}`. Permission and economy values use the selected
fail-safe integrations; those plugins remain optional.

General tags are `{max-warps}`, `{max-allies}`, `{max-enemies}`, `{max-truces}`, `{factionless}`,
and `{total-online}`.

## Rich list tags

Rich tags are `{allies-list}`, `{online-list}`, `{enemies-list}`, `{truces-list}`,
`{offline-list}`, and `{alts}`. Each entry receives its relation or online-state color and configured
hover text. Oversized JSON chat payloads are divided into multiple `AtlasMessage` objects before
delivery. A configured line should contain no more than one rich list tag.

When minimal-show is enabled, an empty rich list suppresses the line. Without minimal-show, its
configured prefix is still sent.

## Failure behavior

- A null input line remains null.
- A line that requires a missing faction or player context is suppressed instead of throwing.
- Console rendering uses faction values and neutral relation colors where player context is
  optional.
- An absent permission, economy, or PlaceholderAPI integration uses its existing safe fallback.
- Unknown text is preserved so a configuration mistake remains visible during testing.

Tag rendering does not load storage or perform a database query. Faction and player values come
from the memory-owned domain objects populated during startup.
