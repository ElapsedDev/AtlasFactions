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

Clicking an invitation from Ember runs `/f alt join Ember`. With `factions.alts`, the invited player can accept without a regular roster spot. Players who also have `factions.join` can type `/f join Ember` to accept the same invitation. Both routes check the alt limit and leave regular members in place.

You still need `factions.alts` during grace, with the roster disabled or if you already have a roster spot. Losing that permission during `/f join Ember` leaves the invitation available for later.

Set `commands.alt` to false in `factions.yml` to suspend alt invitations. Neither `/f join <faction>` nor `/f alt join <faction>` can use a pending alt invitation until you turn alts back on. The invitation stays on file and never takes a regular member slot.

To customize player entries or the empty roster message, edit `list-entry` or `empty` under `alt-settings.alt-menu` in `menus.yml`.
