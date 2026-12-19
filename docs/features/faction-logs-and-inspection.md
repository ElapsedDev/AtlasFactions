# Faction logs and inspection

Faction logs record actions by category. Block inspection is a separate feature that looks up block history through the CoreProtect integration.

| Command | What it does |
| --- | --- |
| `/f logs`, `/f logs bank`, `/f logs claim` | Browse the audit panel or open the bank or claim category directly. Other categories include invitations, role changes, raids, and shields. |
| `/f inspect` | Toggle block inspection. The root registers the command when the block-history provider is active. |

![The audit menu shows one invitation record and lists the details it tracks.](../assets/gameplay/faction-logs-and-inspection.png)

The `commands.logs` and `commands.inspect-mode` settings live in `factions.yml`. Inspection requires the extended build's CoreProtect adapter and a compatible CoreProtect installation. Use the console's `f health` report to check the selected provider.

## Raid history

When a raid ends with both factions present, `/f logs raid` shows the same attacker, defender, opening value and end time to both sides. The opening value describes the defender's measured wealth when the timer started. It says nothing about damage, loot or an award. A missing or incomplete valuation displays **Unavailable**.

The existing numeric `amount` field keeps its opening-value meaning. New records use `-1` when no verified value was available. The bundled menu uses `<opening-value>`, which includes the currency sign when appropriate. Older templates can still use `<amount>`. Check custom lore for an old minus sign or loss label. Earlier attacker-only entries remain in their original history.
