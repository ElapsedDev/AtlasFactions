# TNT Fill

Load nearby dispensers from the faction's TNT vault. The search uses a radius in blocks around the player and only considers dispensers in chunks owned by that player's faction.

The search includes partial chunks at the edge of the radius. With a radius of 30, a dispenser
20 blocks away can qualify even if it is two chunks over. On Folia the command and menu
only inspect chunks owned by the current region thread.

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

The menu rechecks `TNT_FILL` before each transfer. If you leave the faction or lose access while the menu is open, you can no longer load dispensers or return TNT through that menu.

Lowering `tntfill-settings.max-radius` in `menus.yml` takes effect on open menus after
`/f reload`. For example, reducing the maximum from 10 to 5 blocks puts a dispenser
seven blocks away out of range for both loading and returning TNT immediately.

**Example.** With strict fill enabled, `/f tnt fill 16 10` tops up eligible dispensers within ten blocks to 16 TNT each. A dispenser with seven TNT needs nine more. If it holds 15, one TNT in the vault is enough. A dispenser is skipped if the vault cannot cover its shortfall. The menu adds the selected amount.

Both routes charge only for items that fit. A dispenser full of other items costs nothing.
Right-clicking returns up to the selected amount from the first TNT stack in each eligible dispenser.
If the vault has room for three, a stack of 64 drops to 61 and the other stacks stay intact.
A full or over-capacity vault leaves every stack in place.

**Owner settings.** Both routes use the [faction action](ranks-and-permissions.md) `TNT_FILL` for players. The registered `factions.tntfill` node controls tab completion. Set `commands.tnt-fill` in `factions.yml`. The following defaults are in `menus.yml`.

```yaml
# menus.yml
tntfill-settings:
  max-radius: 60
  radius-increments: 5
  strict-fill: true
```
