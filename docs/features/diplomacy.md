# Diplomacy

Allies and truces require a matching relation from both sides. The default server rules treat other factions as enemies and allow zero allies and zero truces.

| Command | What it does |
| --- | --- |
| `/f ally <faction>`, `/f truce <faction>` | Request a friendly relationship. The other faction can return the request. |
| `/f neutral <faction>`, `/f enemy <faction>` | Change your stance toward another faction. |

![Chat confirms the enemy relation with Grove as Iris approaches the wall.](../assets/gameplay/diplomacy.png)

Each faction's choice is saved. If the default is enemy, both factions need to choose neutral or friendlier for hostilities to end. An explicit neutral choice survives a restart.

To allow two allies, set `faction-settings.max-relations.ally` to 2 in `factions.yml`. The limit is checked for both factions.
