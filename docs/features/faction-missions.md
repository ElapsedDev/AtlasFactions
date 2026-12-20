# Faction missions

Open `/f mission` and choose a team objective. Members contribute to the faction's active mission. Completing its target runs the configured reward commands.

| Example objective | What contributes |
| --- | --- |
| Block placement | Placing the material required by the active mission. |
| Fishing and kills | Qualifying catches or kills of the selected entity type. |
| Experience | Earning XP while the corresponding mission is active. |

![With no active mission, the mission picker offers to select a random objective.](../assets/gameplay/faction-missions.png)

Atlas checks `MISSION_CONTROL` when you select or cancel a mission and again when the random picker stops. Losing access during the spin leaves the faction's objective unchanged.

Set `commands.missions` to false in `factions.yml` to pause selection, progress and rewards. Independent quest credit continues. The panel requires the MISSION_CONTROL faction action. In `menus.yml`, `mission-settings` supplies the mission entries, quantities, and rewards. Reward commands can use `<faction>` and `<player>`. For a points reward, a console command such as `f points give <faction> 10` credits the completing faction.

Cancelled breaks, placements, fishing, damage and pearl teleports earn no progress. A placement denied by the build check also earns nothing. Only positive experience counts. Accepted contributions stop at the target, even when one event awards more XP than the mission needs.

Normal events and the spawner integration use the same completion check. Atlas clears the active mission before running its commands so a reward-triggered event cannot complete that mission again. If the console reports a rejected or uncertain reward, check the receiving plugin's records before issuing a manual replacement.
