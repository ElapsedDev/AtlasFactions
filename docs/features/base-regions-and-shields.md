# Base regions and shields

Mark the part of your own territory that counts as your base, then choose its shield window. The SHIELD_TIME upgrade sets the duration available to your faction.

| Command | What it does |
| --- | --- |
| `/f setbaseregion [radius]` | Collect your faction's claims around your position into the base region. The server caps the radius. |
| `/f shield` | Open the shield menu, select a start time, and confirm the change. |
| `/f lockshield`, `/f resetshield <faction>` | Staff controls for locking shield changes or clearing a faction's shield. |

![The shield clock offers a five-hour window from 11 am to 4 pm.](../assets/gameplay/base-regions-and-shields.png)

An active shield is checked for explosions in the base region. Owners can set the delay before a shield change takes effect with `shield-settings.pending-time` in `menus.yml`.

The selected chunks survive a restart. If an older build lost the selection, your land claims
can still be intact. Stand in your base and run `/f setbaseregion [radius]` again. Ask an
operator to [refresh Faction Top](faction-top.md#before-awarding-prizes) before checking the standings.

Unclaiming a chunk, losing it to an overclaim or letting its raid claim expire removes it from
the previous owner's base region. Cancelling an unclaim leaves the region intact. At startup,
the server also removes saved base chunks your faction no longer owns. If you reclaim one,
run `/f setbaseregion [radius]` to include it again. Faction Top also checks current ownership
on each scan.

When no selected chunks remain, members receive the missing-base reminder if
`baseregion-notification.enabled` is on in `factions.yml`. Selecting a base stops the reminder.
