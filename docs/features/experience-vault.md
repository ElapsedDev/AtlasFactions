# Experience vault

Pool experience points and withdraw them later. Amounts are raw XP points, so depositing ten points differs from depositing ten experience levels.

| Command | What it does |
| --- | --- |
| `/f exp` | Show help. Members use `factions.vault` for help, balance, deposits and withdrawals. |
| `/f exp balance` | Read the faction's experience balance. |
| `/f exp deposit <amount>`, `/f exp withdraw <amount>` | Transfer XP between the player and the faction. |
| `/f exp add <faction> <amount>`, `/f exp remove <faction> <amount>` | Adjust the stored amount with administrative access. |

![Chat confirms a deposit of 120 XP and the new faction balance of 120 XP.](../assets/gameplay/experience-vault.png)

The `commands.exp-vault` switch lives in `factions.yml`. Members can also use the experience option in the vault menu.
