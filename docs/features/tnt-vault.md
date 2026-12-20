# TNT vault

Set `commands.tnt-vault` to false in `factions.yml` to stop vault commands, TNT Fill and automatic stacked creeper deposits. Open TNT balance views close on refresh. Stored TNT is preserved.

With the vault off, stacked creeper rewards drop at the death location. For example, 129 TNT drops as two stacks of 64 and one extra item. Large drops arrive over several ticks.

With the vault on, stacked creeper rewards in faction territory fill only the available space. A vault holding 95 of 100 TNT stores five from a reward of ten and drops the other five. If a lower limit leaves the vault over capacity, the balance stays intact and all new rewards drop until space opens up.

The team can pool TNT before a raid. Deposits come from the player's inventory, and withdrawals deliver TNT items. The TNT_STORAGE upgrade sets the faction's storage capacity.

Deposits, withdrawals, dispenser transfers and stacked creeper deposits share one balance
per faction. If two players try to spend the last TNT at the same time, only one transfer
can use it. Withdrawals charge only for items that fit. A staff removal above the current
balance leaves the vault unchanged.

| Command | What it does |
| --- | --- |
| `/f tnt` | Show help for available TNT vault commands. |
| `/f tnt balance` | Check the amount available. |
| `/f tnt deposit <amount>`, `/f tnt withdraw <amount>` | Move TNT between your inventory and faction storage. |
| `/f tnt add <faction> <amount>`, `/f tnt remove <faction> <amount>` | Administrative adjustments to the stored balance. |

![The TNT icon in Faction Vaults shows 64 TNT in storage.](../assets/gameplay/tnt-vault.png)

For example, deposit 64 TNT with `/f tnt deposit 64`. That supply is available to the faction's dispenser-filling command.
