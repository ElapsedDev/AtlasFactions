# Alternate accounts

The alt system lets a faction invite and manage alternate accounts separately. The alt capacity is controlled by the faction's ALTS upgrade.

| Command | What it does |
| --- | --- |
| `/f alt open`, `/f alt close` | Switch between open and invitation-based alt joining. |
| `/f alt invite <player>`, `/f alt revoke <player>` | Issue or revoke an alt invitation. |
| `/f alt join <faction>`, `/f alt kick <player>` | Join as an alt or remove an alt. |

**List availability.** Two handlers register `/f alt list`. The last one takes precedence and has no list output. The alt management menu is present in the source, but this command cannot open it in the current release. Owners can toggle the feature with `commands.alt`.
