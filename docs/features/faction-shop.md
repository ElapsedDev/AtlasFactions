# Faction Shop

Run `/f shop` to open the inventory shop. A purchase spends the team's faction points. The reward commands run for the member who clicked the item.

![Default three-row shop with offers in slots 10, 13, and 16.](menus/shop-layout.png)

| Bundled offer | Price and delivery |
| --- | --- |
| Harvester Hoe | 500 points. The reward calls the server's Harvester Hoes command. |
| Creeper Egg | 5 points. The reward calls the configured give command. |
| Mob Collector | 2 points. The bundled reward is a placeholder. Set a working delivery command before selling it. |

**Set up a reward.** Each entry in `menus.yml` under `shop-settings.items` has a slot, display item, cost, and list of console commands. The shop replaces `<player>` with the buyer's name. It deducts points before running the commands, so try each reward from the console before putting it on sale.

**Example entry.** This is a custom eight-bread reward for a Modern server. Put this entry under the existing shop settings in place of the first offer. Access requires faction membership, `factions.shop`, and the `commands.faction-shop` switch.

```yaml
shop-settings:
  items:
    1:
      slot: 10
      cost: 5
      title: "Bread Bundle"
      material: BREAD
      data: 0
      lore: ["Eight loaves for 5 faction points"]
      url: ""
      commands: ["minecraft:give <player> bread 8"]
```
