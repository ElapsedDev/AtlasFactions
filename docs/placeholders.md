# PlaceholderAPI

Install a compatible [PlaceholderAPI 2 integration](integrations.md) and restart. Check `f health` in the console. Try `%factionsuuid_faction_name%` in a scoreboard that parses PlaceholderAPI for an online player. The legacy identifier `factionsuuid` is intentional.

Normal placeholders require an online player. Missing player context returns an empty string. Use these values for display. Restrict access to sensitive information such as home coordinates and bank balances. Menu tokens like `<faction>` have [their own syntax](menus.md).

## Player

| Placeholder | Value |
| --- | --- |
| `%factionsuuid_player_in_faction%` | Yes or No |
| `%factionsuuid_player_is_leader%` | Yes or No |
| `%factionsuuid_player_role_name%` | Readable role name |
| `%factionsuuid_player_role%` | Role prefix for a faction member |
| `%factionsuuid_player_role_prefix%` | Player's resolved role prefix |
| `%factionsuuid_player_power_current%` | Rounded power |
| `%factionsuuid_player_power_max%` | Rounded power limit |
| `%factionsuuid_player_lastseen%` | Online label or elapsed time |
| `%factionsuuid_player_lff%` | Whether the player has a live listing. Empty when player profiles are disabled. |
| `%factionsuuid_faction_recruiting%` | Whether the faction has a live recruitment listing. Empty when faction listings are disabled. |
| `%factionsuuid_player_kills%` | Kills |
| `%factionsuuid_player_deaths%` | Deaths |
| `%factionsuuid_chat_mode%` | Current chat mode |
| `%factionsuuid_grace%` | Server grace status |

## Faction

| Placeholder | Value |
| --- | --- |
| `%factionsuuid_faction_name%` | Tag or configured no-faction prefix |
| `%factionsuuid_faction_name_at_location%` | Owner of the player's current chunk or wilderness |
| `%factionsuuid_faction_description%` | Description |
| `%factionsuuid_faction_founded%` | Formatted founding date |
| `%factionsuuid_faction_open_status%` | Recruitment policy |
| `%factionsuuid_faction_leader%` | Display name, possibly shortened, or Server |
| `%factionsuuid_faction_size%` | Member count |
| `%factionsuuid_faction_online%` | Members online |
| `%factionsuuid_faction_offline%` | Members offline |
| `%factionsuuid_faction_member_limit%` | Configured member cap |
| `%factionsuuid_faction_allies%` | Ally count |
| `%factionsuuid_faction_enemies%` | Enemy count |
| `%factionsuuid_faction_truces%` | Truce count |
| `%factionsuuid_faction_kills%` | Faction kills |
| `%factionsuuid_faction_deaths%` | Faction deaths |
| `%factionsuuid_faction_power_current%` | Rounded power |
| `%factionsuuid_faction_power_max%` | Rounded maximum power |
| `%factionsuuid_faction_power_boost%` | Bonus or penalty label, empty at zero |
| `%factionsuuid_faction_claims%` | Claimed chunk count |
| `%factionsuuid_faction_raidable%` | Configured raidability label based on land and power |
| `%factionsuuid_faction_warps%` | Warp count |
| `%factionsuuid_faction_home_world%` | Home world if available |
| `%factionsuuid_faction_home_x%` | Home block X |
| `%factionsuuid_faction_home_y%` | Home block Y |
| `%factionsuuid_faction_home_z%` | Home block Z |
| `%factionsuuid_faction_bank_balance%` | Balance using the economy format or the off label at zero |
| `%factionsuuid_faction_bank_balance_human%` | Short balance or the off label at zero |
| `%factionsuuid_faction_tnt_balance%` | Stored TNT |

<a id="levels-and-quests"></a>

## Faction progression

Progression values return zero when the system is disabled, the faction is special or the player is an excluded alt.

| Placeholder | Value |
| --- | --- |
| `%factionsuuid_faction_level%` | Current level |
| `%factionsuuid_faction_xp%` | Total XP |
| `%factionsuuid_faction_xp_remaining%` | XP until the next level or zero at the cap |
| `%factionsuuid_player_faction_xp%` | Personal XP contribution |
| `%factionsuuid_faction_achievements_total%` | Visible achievements, excluding locked secrets |
| `%factionsuuid_faction_achievements_completed%` | Earned achievements including permanent tiers |
| `%factionsuuid_faction_perks_active%` | Number of active perks |
| `%factionsuuid_faction_perks_slots%` | Total perk slots at the current level |
| `%factionsuuid_faction_quests_total%` | Number of configured quests when enabled |
| `%factionsuuid_faction_quests_completed%` | Completed objectives in the current periods |

## Faction Top

Replace the final `1` in the position example with a positive rank. Missing positions return `N/A`.

| Placeholder | Value |
| --- | --- |
| `%factionsuuid_faction_position_1%` | First-place faction tag |
| `%factionsuuid_faction_value_spawner%` | Spawner value |
| `%factionsuuid_faction_value_block%` | Block value |
| `%factionsuuid_faction_value_item%` | Item value |
| `%factionsuuid_faction_value_total%` | Total, using the previous check value during an incomplete scan |
| `%factionsuuid_faction_top_peak%` | Record measured value |
| `%factionsuuid_faction_top_lead_minutes%` | Whole minutes of verified outright leadership |
| `%factionsuuid_faction_top_hour%` | Change over one hour when measured |
| `%factionsuuid_faction_top_day%` | Change over 24 hours when measured |
| `%factionsuuid_faction_top_movement%` | Places gained since the previous complete round |
| `%factionsuuid_faction_value_verified%` | Whether the value is verified |

## Relational

These require a formatter that supplies two online players in order.

| Placeholder | Value |
| --- | --- |
| `%rel_factionsuuid_relation%` | First player's relationship to the second |
| `%rel_factionsuuid_relation_color%` | Color of that relationship |
| `%rel_factionsuuid_ftop_place%` | First player's faction position or zero when unavailable |
