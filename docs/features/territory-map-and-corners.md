# Territory map and corners

Use the map to see who controls nearby land. Use the corners panel to check ownership at map corners set by the server owner.

| Command | What it does |
| --- | --- |
| `/f map`, `/f map on`, `/f map off` | Show the territory map or toggle automatic map updates. |
| `/f showclaims`, `/f seechunk`, `/f mapheight [height]` | List claims, mark chunk boundaries, or change your map height. |
| `/f claimat <world> <x> <z>` | Used by clickable maps. Coordinates identify a chunk within the player's current map bounds. |
| `/f corners` | Choose a configured panel and inspect which faction owns each corner. |

![Hovering over a claim in the chat map identifies its owner as Grove.](../assets/showcase/territory.png)

Map display settings live in `factions.yml`. Corner locations and menu entries live under `corner-settings` in `menus.yml`.
