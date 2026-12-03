# Faction missions

Open `/f mission` and choose a team objective. Members contribute to the faction's active mission. Completing its target runs the configured reward commands.

| Example objective | What contributes |
| --- | --- |
| Block placement | Placing the material required by the active mission. |
| Fishing and kills | Qualifying catches or kills of the selected entity type. |
| Experience | Earning XP while the corresponding mission is active. |

The panel requires the MISSION_CONTROL faction action. In `menus.yml`, `mission-settings` supplies the mission entries, quantities, and rewards. Reward commands can use `<faction>` and `<player>`. For a points reward, a console command such as `f points give <faction> 10` credits the completing faction.
