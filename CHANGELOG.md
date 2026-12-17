# Changelog

## Community source release candidate

- Keep live settings, home timestamps and faction rankings intact during saves. Preserve role changes in faction history.
- Preserve valid JSON on backup failures and recover the board and raid metadata together. A failed first save of a legacy board can retry without restarting. See [downgrade precautions](docs/storage.md#board-downgrades-and-recovery) before switching builds.
- Enforce raid allowances per chunk, recheck claim access and defender power on transfer, and remove lost land from base regions.
- Prevent simultaneous raid starts by one attacker. Honor custom phase thresholds through expiry and show the defender's opening value in both factions' raid histories.
- Retry incomplete value scans once, including failed spawner reads. Keep prior scores provisional after reload. Only current standings announce takeovers. Ties use faction IDs.
- Ignore cancelled mission events and clear completed objectives before dispatching rewards.
- Disable unconfigured shop offers, display the charged cost and distinguish command submission from confirmed delivery. Flag exceptions and partial dispatch for staff review.
- Add a GitBook-style handbook with individual feature pages, menu layouts, configuration examples, and a printable edition.
- Build the Modern distribution using public dependency repositories. Build the three Legacy NMS modules against locally provisioned Spigot implementations. Additional integrations can be enabled with separately supplied, checksum-verified APIs.
- Include upstream notices, installation instructions and a history-free source package.
- Remove obsolete activation settings and the unused bot template. Upgrades clear the retired key from the main configuration.
- Check map claim coordinates relative to the player's current chunk and record the actual claimed chunk for map and line claims.
- Route vault menu transfers through the same command handlers as typed commands. Handle rejected economy transfers, partial inventory operations and fractional bank balances.
- Update the bundled Apache Commons Lang to 3.18.0 to pick up the fix for CVE-2025-48924.
- Apply normal damage protection in worlds named Arenas. Servers that want a PvP exception can configure worldsIgnorePvP.
