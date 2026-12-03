# Faction logs and inspection

Faction logs record actions by category. Block inspection is a separate feature that looks up block history through the CoreProtect integration.

| Command | What it does |
| --- | --- |
| `/f logs`, `/f logs bank`, `/f logs claim` | Browse the audit panel or open the bank or claim category directly. Other categories include invitations, role changes, raids, and shields. |
| `/f inspect` | Toggle block inspection. The root registers the command when the block-history provider is active. |

The `commands.logs` and `commands.inspect-mode` settings live in `factions.yml`. Inspection requires the extended build's CoreProtect adapter and a compatible CoreProtect installation. Use the console's `f health` report to check the selected provider.
