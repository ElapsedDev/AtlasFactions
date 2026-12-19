# Faction points

Points belong to the faction. The shop spends these points, and server owners can use them for upgrades or award them through reward commands.

| Command | What it does |
| --- | --- |
| `/f points` | Show help for available points commands. |
| `/f points balance [faction]` | Show a faction's point balance. |
| `/f points give <faction> <amount>`, `/f points remove <faction> <amount>` | Award or deduct points with management access. |
| `/f points clear <faction>` | Reset the point balance to zero. Faction strikes stay intact. |

![The balance command reports nine points for the faction.](../assets/gameplay/faction-points.png)

A staff award of `/f points give Ember 10` gives Ember ten points to spend as a team. Owners can toggle the module with `commands.points`.

The maximum balance is 2,147,483,647 points. A reward that reaches this limit credits only the space
left in the balance. Quest, achievement and level announcements show the amount credited. Point purchases check
the available balance again before charging, including when another member spends points at the same time.
