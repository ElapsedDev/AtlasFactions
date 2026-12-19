# Faction roster

The roster holds places on the team. A leader can reserve a spot before the player joins. With the bundled settings, there are 15 spots and grace is off.

| Command | What it does |
| --- | --- |
| `/f roster` | Show help for available roster commands. |
| `/f roster add <player>` | Reserve a spot. The founder already occupies one. |
| `/f roster list` | Open the roster panel. Each entry shows a player and the elapsed time since their spot was added. |
| `/f roster remove <player>` | Free the spot. The command checks the rotation cooldown outside grace. Use `/f kick <player>` separately to end active membership. |

![Two occupied roster slots with Rowan’s entry highlighted.](../assets/gameplay/faction-roster.png)

**Recruit a teammate.** Run `/f roster add River`, then `/f invite River`. River runs `/f join Ember` if the faction tag is Ember. Outside grace, the join handler checks roster membership even for an open faction.

**Owner settings.** Enable `commands.roster` in `factions.yml`. In `menus.yml`, the rotation cooldown is in milliseconds. The bundled value is 24 hours. The `roster-menu` section controls the player entry and its description.

```yaml
# menus.yml
roster-settings:
  max-roster-members: 15
  rotation-cooldown: 86400000
```
