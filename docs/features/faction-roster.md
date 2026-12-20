# Faction roster

The roster holds places on the team. A leader can reserve a spot before the player joins. With the bundled settings, there are 15 spots and grace is off.

| Command | What it does |
| --- | --- |
| `/f roster` | Show help for available roster commands. |
| `/f roster add <player>` | Reserve a spot. The founder already occupies one. |
| `/f roster list` | Open the roster panel. Each entry shows a player and the elapsed time since their spot was added. |
| `/f roster remove <player>` | Free the spot. The command checks the rotation cooldown outside grace. Use `/f kick <player>` separately to end active membership. |

![Two occupied roster slots with Rowan’s entry highlighted.](../assets/gameplay/faction-roster.png)

**Recruit a teammate.** Run `/f roster add River`, then `/f invite River`. River runs `/f join Ember` if the faction tag is Ember. With the roster enabled, regular recruits need a spot outside grace even in an open faction. [Invited alts](alternate-accounts.md) use separate slots.

**Full factions.** The separate `factionMemberLimit` in `conf.json` defaults to `0` (unlimited). At the limit, a rostered player can replace an offline member when the roster is enabled. The leader is protected. If the roster is off, an ordinary join cannot replace anyone.

**Owner settings.** Set `commands.roster` to false in `factions.yml` and restart to remove the roster requirement for both invitations and joining. Closed factions still require an invitation. In `menus.yml`, the rotation cooldown is in milliseconds. The bundled value is 24 hours. The `roster-menu` section controls the player entry and its description.

```yaml
# menus.yml
roster-settings:
  max-roster-members: 15
  rotation-cooldown: 86400000
```
