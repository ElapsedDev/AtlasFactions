# Faction chest and vaults

Use the chest for shared items and the vault menu for balances. Leaders can grant the chest and vault actions separately.

| Command | What it does |
| --- | --- |
| `/f chest` | Open the faction's shared item inventory. Its size follows the CHEST_STORAGE upgrade. |
| `/f vault` | Choose the money, experience, or TNT balance. Each has its own transfer controls and corresponding commands. |
| `/f invsee <player>` | Inspect an online teammate's inventory when authorized. |

The inventory view checks `INVENTORY_SEE` on each refresh. It clears and closes if you lose access, either player leaves the faction or the teammate disconnects. Set `commands.inventory-see` to false in `factions.yml` to disable inspection.

![Ember’s shared chest has nine empty slots above the player’s personal inventory.](../assets/gameplay/faction-chest-and-vaults.png)

The chest title uses `chest-settings.title` in `factions.yml`. After a faction rename or a title
change, everyone viewing the chest keeps sharing the same inventory. The new title appears
on the next open after all viewers close it. Chest records continue under the same faction.

## Access and records

Set `commands.chest` to false in `factions.yml` to turn off access without losing items. The chest checks access again on clicks and drags into shared slots. If a member loses
access while the chest is open, the next such action is cancelled and the chest closes.
The admin bypass preview opened with `/f chest <faction>` is read-only. It clears and closes
on the next refresh if bypass ends, the chest is disabled or its size changes.
After a storage upgrade, reopen the preview to see the new slots.

The vault selector and the money, experience and TNT screens check your faction,
the `VAULT` action and `commands.vault` on refresh and before acting on a click.
If you lose access, the menu closes without moving funds or items. Direct transfer
commands keep their own permission checks.

Disabling `commands.tnt-vault` closes open TNT balance views on refresh and removes TNT
from the selector. Money and experience remain available under their own settings.

Taking half of nine diamonds records five. Swapping stacks records the withdrawal and
deposit separately. Dragging across both inventories records only the items added to
chest slots. Cancelled actions leave no record.

Bundle transfers record the item and quantity that actually moved. If a bundle has
room for four of the ten diamonds you take from the chest, the log shows a withdrawal
of four diamonds. Moving the whole bundle records the bundle itself.

## Restrict deposits

Edit `chest-settings.blacklisted-items` in `factions.yml`. Use material names such as
`DIAMOND`, including new materials recognized by your server. Legacy values such as
`STONE:1` for granite and `WOOL:14` for red wool also work. The default `STONE:0`
blocks stone. Unknown names and invalid data values produce a warning and are skipped.
Set `blacklisted-items: []` to allow all items. Reloading applies changes to open
chests. Members can still withdraw previously stored items.

Rules match the deposited item's material, regardless of its display name. They do not
scan inside stored containers. While a rule is active, take items out of bundles in
your own inventory before placing them in the chest.

Edit the balance menu under `vault-settings` in `menus.yml`.
