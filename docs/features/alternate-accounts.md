# Alternate accounts

The alt system lets a faction invite and manage alternate accounts separately. The alt capacity is controlled by the faction's ALTS upgrade.

| Command | What it does |
| --- | --- |
| `/f alt` | Show help for available alt commands. |
| `/f alt open`, `/f alt close` | Switch between open and invitation-based alt joining. |
| `/f alt invite <player>`, `/f alt revoke <player>` | Issue or revoke an alt invitation. |
| `/f alt join <faction>`, `/f alt kick <player>` | Join as an alt or remove an alt. |
| `/f alt list` | Browse joined alts in name order, 45 per page. Pending invitations are excluded. |

![The faction alt list marks Iris as an ALT.](../assets/gameplay/alternate-accounts.png)

The list is read-only. Factions can grant `ALT_LIST` and `ALT_KICK` independently. Kicking or banning an alt frees its slot and removes it from the list.

Server owners can toggle the feature with `commands.alt` in `factions.yml`. To customize player entries or the empty roster message, edit `list-entry` or `empty` under `alt-settings.alt-menu` in `menus.yml`.
