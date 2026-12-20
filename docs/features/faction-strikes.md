# Faction strikes

Set `commands.strikes` to false in `factions.yml` to close strike commands and prevent menu removals. The faction keeps its existing records.

Staff can record a reason for a faction strike. Authorized users can review the faction's strike history.

| Command | What it does |
| --- | --- |
| `/f strikes` | Show help for available strike commands. |
| `/f strikes give <faction> <reason>` | Record a strike and its reason against the specified faction. |
| `/f strikes info [faction]` | Show strikes for a faction or use your own by default. |

![A strike tooltip identifies Rowan as the issuer and a missed shield window as the reason.](../assets/gameplay/faction-strikes.png)

Use `strike-settings` in `menus.yml` to customize the presentation of recorded strikes.
