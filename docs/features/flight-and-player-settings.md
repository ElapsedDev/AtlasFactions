# Flight and player settings

Faction flight follows the server's territory and nearby-player rules. Members can also choose personal display settings and notifications.

| Command | What it does |
| --- | --- |
| `/f fly [on/off]`, `/f particle` | Toggle flight or open the flight-particle picker. |
| `/f stealth`, `/f settings` | Toggle the player's stealth setting or open personal preferences. |
| `/f tt`, `/f logins`, `/f spawner` | Toggle territory-change notices, login monitoring, or spawner monitoring. |
| `/f coords`, `/f near`, `/f focus <player>` | Share coordinates, find nearby faction members, or mark a focus target for the faction. |

![The personal settings menu shows login alerts disabled.](../assets/gameplay/flight-and-player-settings.png)

Repeat `/f focus <player>` on the same target to clear focus. Focus ends when the target
disconnects or the server restarts. On servers with equipment updates, your faction sees
the target in yellow. Other factions keep their own tracker colors.

The root command registers flight and focus when their switches are active. See `commands.fly` and `commands.focus` in `factions.yml` and `fly-settings` in `menus.yml`.
