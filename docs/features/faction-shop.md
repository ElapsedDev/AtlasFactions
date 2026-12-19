# Faction Shop

Run `/f shop` to open the inventory shop. A purchase spends the team's faction points. The reward commands run for the member who clicked the item.

![The Creeper Egg offer shows a price of five points and a quantity of three.](../assets/gameplay/faction-shop.png)

<details>
<summary>Example layout with a third offer</summary>

![Example layout with a configured third reward in slot 16.](menus/shop-layout.png)

</details>

| Bundled offer | Price and delivery |
| --- | --- |
| Harvester Hoe | 500 points. The reward calls the server's Harvester Hoes command. |
| Creeper Egg | 5 points. The reward calls the configured give command. |
| Mob Collector | Disabled until you configure delivery. The example cost is 2 points. |

## Set up a reward

Each entry in `menus.yml` under `shop-settings.items` needs a slot, display item, nonnegative integer cost and a list of console commands. Use `<cost>` in the display text and `<player>` in commands. Set `commands: []` to disable an example quietly. Missing commands, invalid entries and the old placeholder disable the offer and log its configuration path.

An explicit item list replaces the bundled offers. Atlas leaves missing prices and commands unset so a partial definition cannot charge for a different reward. Replace any hardcoded prices in custom lore with `<cost>`.

For an optional [faction level](faction-progression.md) requirement, set `minimum-level` on the offer and use `<level>` in its lore. The shop checks the current level before charging. Omit the setting or use zero for unrestricted offers. A positive requirement keeps the offer locked while levels are disabled.

The bundled [Merchant perk](faction-progression.md#perks) takes 10% off point prices. The shop rounds the saving down, so the 500-point hoe costs 450 points and the 5-point egg still costs 5. If the price changes between display and purchase, the shop rejects the old price without spending points. Reopen the offer to see its current cost.

Test each command as console with your installed plugins and server version. Atlas checks every command label before spending points. Bukkit can report a successful dispatch even when a registered command returns `false` or prints usage. Later commands can still run. The shop confirms submission only. Check actual delivery in the receiving plugin.

**Example entry.** This is a custom eight-bread reward for a Modern server. Put this entry under the existing shop settings in place of the first offer. Access requires faction membership, `factions.shop`, and the `commands.faction-shop` switch.

```yaml
# menus.yml
shop-settings:
  items:
    1:
      slot: 10
      cost: 5
      title: "Bread Bundle"
      material: BREAD
      data: 0
      lore: ["Eight loaves for <cost> faction points"]
      url: ""
      commands: ["minecraft:give <player> bread 8"]
```

## Resolve a failed purchase

- If the offer changed, the player left the faction or a command is unavailable, the balance stays unchanged. If Bukkit rejects the first dispatch before execution, the shop refunds the debit.
- If a command throws or a later command is rejected, Atlas stops the sequence. The console records the faction ID, buyer UUID, offer, cost and command number. The debit stays in place pending staff review.
- Check the reward provider's history before refunding points or delivering a missing reward. For multi-command offers, verify each step separately.
