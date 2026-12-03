# Faction upgrades

Open `/f upgrades` to select the next level of a faction upgrade. For example, a larger TNT store lets the team stockpile more supplies. A WARPS upgrade raises the number of named destinations it can set.

| Upgrade | What changes |
| --- | --- |
| TNT_STORAGE and CHEST_STORAGE | Capacity for stored TNT and the shared item chest. |
| SHIELD_TIME and RAID_CLAIMS | The shield duration and the number of temporary raid chunks available to the faction. |
| WARPS and ALTS | The limits for faction warps and alternate accounts. |

**Payment.** The bundled `upgrade-settings.vault` value in `menus.yml` is true, so a purchase uses the buying player's economy balance. Set it to false to spend faction points instead. Configure each level's cost and benefit in the same section.
