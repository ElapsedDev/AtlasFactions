# ADR-0010: No Private Addon Loader

## Status

Accepted on 2026-09-01. Reverses the original private addon-loader plan.

## Context

AtlasFactions originally reserved a later phase for discovering and loading private addon JARs.
That design would duplicate parts of Bukkit's plugin lifecycle and introduce additional manifest,
dependency, classloader, cleanup, trust, and compatibility responsibilities.

AtlasFactions already exposes established manager entry points and Bukkit events that another
plugin can use through the server's normal dependency system.

## Decision

AtlasFactions will not implement an addon directory, private addon classloaders, addon manifests,
hot loading, or a separate addon lifecycle. Phase 12 is removed from the roadmap.

Third-party extensions remain ordinary Bukkit plugins. They may declare AtlasFactions as a
dependency or soft dependency and use the documented `Factions`, `FPlayers`, faction/player
contracts, and supported events. Optional integrations maintained by AtlasFactions remain direct,
versioned integration projects.

## Consequences

- AtlasFactions has one plugin lifecycle and no second classloading system to maintain.
- Server administrators use the standard Bukkit plugin directory and dependency rules.
- Third-party plugins do not receive access to internal storage, NMS, or platform implementations.
- New built-in gameplay features may use internal registries when useful, but no design is forced
  solely to support a private addon loader.
- Adding a private loader in the future requires a new architecture decision and a concrete need.
