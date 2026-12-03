# Changelog

## Community source release candidate

- Add a GitBook-style handbook with individual feature pages, menu layouts, configuration examples, and a printable edition.
- Build the Modern distribution using public dependency repositories. Build the three Legacy NMS modules against locally provisioned Spigot implementations. Additional integrations can be enabled with separately supplied, checksum-verified APIs.
- Include upstream notices, installation instructions and a history-free source package.
- Remove obsolete activation settings and the unused bot template. Upgrades clear the retired key from the main configuration.
- Check map claim coordinates relative to the player's current chunk and record the actual claimed chunk for map and line claims.
- Route vault menu transfers through the same command handlers as typed commands. Handle rejected economy transfers, partial inventory operations and fractional bank balances.
- Update the bundled Apache Commons Lang to 3.18.0 to pick up the fix for CVE-2025-48924.
- Apply normal damage protection in worlds named Arenas. Servers that want a PvP exception can configure worldsIgnorePvP.
