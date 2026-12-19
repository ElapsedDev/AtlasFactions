# TNT Fill

Load nearby dispensers from the faction's TNT vault. The search uses a radius in blocks around the player and only considers dispensers in chunks owned by that player's faction.

![The radius control shows a five-block search radius, a maximum of sixty and the mouse controls.](../assets/gameplay/tnt-fill.png)

<details>
<summary>Default Fill, Radius and Vault slots</summary>

![Default dispenser menu showing Fill, Radius, and Vault controls in slots 2, 4, and 6.](menus/tnt-fill-layout.png)

</details>

| Command or control | What it does |
| --- | --- |
| `/f tnt fill <amount> <radius>` | Run a fill directly. With strict fill enabled, the amount is the target total per dispenser. |
| `/f tnt menu` | Open the fill panel. Left-click the fill button to load TNT, right-click to return TNT to the vault, or middle-click to switch between 1 and 64. |
| Radius button | Left-click to increase the search radius, right-click to decrease it, or middle-click to reset to one increment. |

**Example.** With enough TNT in the vault, `/f tnt fill 16 10` tops up eligible dispensers within ten blocks toward 16 TNT each under the default strict setting. The menu uses its own fill routine and adds the selected amount. Strict fill applies to the typed command.

**Owner settings.** Both routes use the [faction action](ranks-and-permissions.md) `TNT_FILL` for players. The registered `factions.tntfill` node controls tab completion. Set `commands.tnt-fill` in `factions.yml`. The following defaults are in `menus.yml`.

```yaml
# menus.yml
tntfill-settings:
  max-radius: 60
  radius-increments: 5
  strict-fill: true
```
