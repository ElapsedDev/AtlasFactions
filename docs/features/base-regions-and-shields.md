# Base regions and shields

Mark the part of your own territory that counts as your base, then choose its shield window. The SHIELD_TIME upgrade sets the duration available to your faction.

| Command | What it does |
| --- | --- |
| `/f setbaseregion [radius]` | Collect your faction's claims around your position into the base region. The server caps the radius. |
| `/f shield` | Open the shield menu, select a start time, and confirm the change. |
| `/f lockshield`, `/f resetshield <faction>` | Staff controls for locking shield changes or clearing a faction's shield. |

An active shield is checked for explosions in the base region. Owners can set the delay before a shield change takes effect with `shield-settings.pending-time` in `menus.yml`.

Unclaiming a chunk, losing it to an overclaim or letting its raid claim expire removes it from the previous owner's base region. Cancelling an unclaim leaves the region intact. The new owner must select the chunk for their own base. Faction Top scans check current board ownership even when an older saved region contains extra chunks.
