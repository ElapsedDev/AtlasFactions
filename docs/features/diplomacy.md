# Diplomacy

Allies and truces require a matching relation from both sides. The default server rules treat other factions as enemies and allow zero allies and zero truces.

| Command | What it does |
| --- | --- |
| `/f ally <faction>`, `/f truce <faction>` | Request a friendly relationship. The other faction can return the request. |
| `/f neutral <faction>`, `/f enemy <faction>` | Change your stance toward another faction. |

To allow two allies, set `faction-settings.max-relations.ally` to 2 in `factions.yml`. The limit is checked for both factions.
