# Invitations and bans

Outside grace, add regular recruits to the [roster](faction-roster.md) before inviting them if the roster is enabled. Revoking an invitation leaves the roster spot intact.

| Command | What it does |
| --- | --- |
| `/f invite <player>`, `/f join <faction>` | Invite a player, then join using the faction tag. |
| `/f join <faction> <player>` | With `factions.join` and `factions.join.others`, move another player into a faction. The joining player's ban, invitation and roster status apply. |
| `/f invite list`, `/f showinvites` | See pending invitations for your faction. Both commands require `factions.showinvites`. |
| `/f deinvite <player>` | Revoke an outstanding invitation. |
| `/f kick <player>`, `/f ban <player>` | Remove a member or bar a player from joining. |
| `/f banlist [faction]`, `/f unban <player>` | Review bans or allow a player to join again. |

![Chat shows Iris added to the roster, invited and listed among pending invitations.](../assets/gameplay/invitations-and-bans.png)

[Alt invitations](alternate-accounts.md) use separate slots. An invited player with `factions.alts` can accept without a regular roster spot. Using `/f join <faction>` to accept your own alt invitation requires both `factions.join` and `factions.alts`. Moving someone else with `/f join <faction> <player>` still checks their roster status.

Grant `factions.join.any` only to trusted staff. It bypasses normal admission checks, as does active administrator bypass mode.
