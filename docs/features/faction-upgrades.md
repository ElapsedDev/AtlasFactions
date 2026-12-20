# Faction upgrades

Open `/f upgrades` to select the next level of a faction upgrade. For example, a larger TNT store lets the team stockpile more supplies. A WARPS upgrade raises the number of named destinations it can set.

| Upgrade | What changes |
| --- | --- |
| TNT_STORAGE and CHEST_STORAGE | Capacity for stored TNT and the shared item chest. |
| SHIELD_TIME and RAID_CLAIMS | The shield duration and the number of temporary raid chunks available to the faction. |
| WARPS and ALTS | The limits for faction warps and alternate accounts. |

The WARPS entry shows purchased capacity and the active perk bonus separately. In custom `menus.yml` entries, use `<purchased-expansion>` and `<perk-expansion>` for that breakdown. The current and next limits (`<current-expansion>` and `<next-expansion>`) both include the active bonus.

If two members open the same offer and one buys it, the other member's old menu cannot charge them for that tier. Atlas checks the current level and faction permissions again before taking money or points. Review the refreshed price before buying the next level.

![The warp upgrade shows ten purchased slots, no perk bonus and a next capacity of fifteen.](../assets/gameplay/faction-upgrades.png)

To stop purchases and passive upgrade effects, set `upgrade-settings.enabled` to false in `menus.yml`. Existing capacities stay in place. To close just the menu, disable `commands.upgrades` in `factions.yml`.

**Individual offers.** Turning off `commands.chest`, `commands.tnt-vault`, `commands.alt`, `commands.warp` or `commands.raidclaims` hides the matching upgrade. Shield time requires both `commands.faction-shields` and `shield-settings.enabled`. An old menu cannot charge for a disabled offer. Re-enabling a feature restores access to its purchased level.

**Payment.** The tooltip in this example says “points” because the currency label is part of the item lore. The bundled `upgrade-settings.vault` value in `menus.yml` is true, so a purchase uses the buying player's economy balance. Set it to false to spend faction points. Match the lore to your payment setting when you configure each level's cost and benefit.
