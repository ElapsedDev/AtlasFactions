# Ranks and permissions

Promote trusted members and assign actions such as opening the shared chest or using TNT Fill. Use the [command index](../commands.md) to see which check applies to a player.

| Command | What it does |
| --- | --- |
| `/f promote <player>`, `/f demote <player>` | Move a member up or down one rank. |
| `/f mod <player>`, `/f coleader <player>`, `/f admin <player>` | Assign moderator, manage co-leadership, or transfer faction leadership. |
| `/f defaultrole <role>`, `/f perm` | Choose the starting rank or open the permissions panel. |

![The faction permissions grid highlights the Warps action that grants access to faction destinations.](../assets/gameplay/ranks-and-permissions.png)

Operators and players using administrator bypass still need faction membership where required. They skip the route's node, rank and action checks. Individual commands can have further restrictions.

- **Bukkit routes** check the player's server node and any required rank.
- **Faction routes** let the leader through. For other players, `DENY` blocks the action and `ALLOW` grants it. When access is undefined, the router checks the fallback rank if one is set. With no fallback, it allows the action.

For example, use `/f perm` to control `TNT_FILL`. Changing `factions.tntfill` alone affects tab completion but cannot prevent a member from typing `/f tnt menu`. Edit the permission panel under `perm-settings` in `menus.yml`.
