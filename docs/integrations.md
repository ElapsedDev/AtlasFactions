# Optional integrations

Standalone factions and JSON storage work without optional plugins. Use the administrator command `/f health` to see the providers selected on a running server.

| Integration | Build profile | Purpose |
| --- | --- | --- |
| Vault permissions, LuckPerms 5 | Default | Permission and metadata integration |
| Vault economy | Default | Balance and transfer operations using a registered economy provider |
| PlaceholderAPI 2 | Default | Faction placeholders |
| WorldGuard 7 | Default | Region policy |
| WorldGuard 6 | Additional APIs | Legacy region policy |
| EssentialsX 2 | Additional APIs | Essentials integration |
| CombatTagPlus 1 | Additional APIs | Combat-tag checks |
| CoreProtect API 5+ | Additional APIs | Block-history inspection |
| PrinterMode 1 | Additional APIs | Printer events and policy |
| AtlasStacker, AdvancedSpawners, FactionsKore | Additional APIs | Spawner events or stacked-spawner counts |

Service descriptors register Atlas adapters. Install each external plugin separately and check its server-version compatibility. If a dependency is installed and the matching Atlas adapter was omitted at build time, its hook can report unsupported or degraded. [Build profiles](dependencies.md) · [Failure handling](failure-policy.md)
