# Faction bank

Members can pool money in a faction balance. Cash transfers require Vault and a registered economy provider on the server.

| Command | What it does |
| --- | --- |
| `/f money`, `/f bank` | Show help for available bank commands. |
| `/f bank balance` | Read the faction's cash balance. |
| `/f bank deposit <amount>`, `/f bank withdraw <amount>` | Move money between your account and the faction. Both accept `all` for the available balance. |
| `/f bank add <faction> <amount>`, `/f bank remove <faction> <amount>` | Adjust a faction's bank balance with administrative access. |
| `/f drain <player>`, `/f drain all` | With drain access, transfer eligible faction members' balances to the caller. This is a separate command from a bank deposit. |

![The gold ingot in Faction Vaults shows the faction’s cash balance as $0.](../assets/gameplay/faction-bank.png)

For example, `/f bank deposit 100` moves 100 into the faction account. Owners control the bank commands with `commands.money-vault` and draining with `commands.drain`.
