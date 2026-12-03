# Faction Top

Use the rankings to see which faction has the highest measured value. Leaders can inspect a faction's entry to see the configured breakdown and how its position compares with other factions.

| Command | What it does |
| --- | --- |
| `/f top` | Show the leaderboard ordered by current value. Hover over an entry to read its configured breakdown. |
| `/f ptop` | Show the leaderboard ordered by potential value. |
| `/f top update` | Request a fresh calculation as an operator or bypassing administrator. |

The bundled rules count value inside the base region by default. Set block and spawner values under `factiontop-settings` in `factions.yml`. The bundled ranking shows ten entries per page and processes 30 chunks per tick. The update interval below is 30 minutes.

```yaml
factiontop-settings:
  entries: 10
  chunks-per-tick: 30
  update-interval: 1800000
```
