# Core API

## Status

The supported API and complete normal Bukkit plugin now live together in `:core`. Package names
remain unchanged, so existing source calls continue to use the familiar managers:

```java
FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
Faction faction = fPlayer.getFaction();
```

`Factions`, `FPlayers`, `Faction`, and `FPlayer` retain their established Java visibility and
manager lookup entry points. Rich messages use the Core-owned `AtlasMessage` type through the
overloaded `FPlayer#sendMessage` methods. The locked signature records this intentional replacement
of the former Fanciful type. AtlasFactions does not add marker annotations on top of Java's access
modifiers.

## Supported contract

The compatibility-locked entry points are `Factions`, `FPlayers`, `Faction`, and `FPlayer`, plus
the supporting types present in their public signatures. Other public classes are not automatically
promised as stable API.

API changes follow these rules:

1. Preserve the established manager calls unless a reviewed correctness issue requires otherwise.
2. Delegate convenience overloads to one canonical lookup implementation.
3. Keep storage implementations, NMS types, optional-plugin APIs, and mutable internal collections
   out of supported signatures.
4. Document whether returned data is live, cached, detached, or a snapshot.
5. Document lifecycle, nullability, thread ownership, and creation behavior.
6. Deprecate supported members before removal whenever technically possible.

Compatible additions may be made in normal feature releases. A breaking supported-API change
requires a deliberate signature-baseline update and migration note. AtlasFactions does not provide
a separate API artifact or private addon loader; normal Bukkit plugins may depend or soft-depend on
the Bukkit plugin name `Factions` and use the supported Core surface after it enables. See the [addon example](developers.md).

## Ownership

The `:core` project contains:

```text
Factions and FPlayers manager contracts
Faction and FPlayer contracts
MemoryFactions and MemoryFPlayers registries
FactionsStore and FPlayersStore contracts
domain types required by the supported signatures
platform service contracts for messages, settings presentation, scheduling, chunks, equipment, and providers
internal compatibility contracts for materials, item data, presentation, particles, and versions
plugin startup and shutdown, configuration, commands, listeners, menus, and gameplay tasks
```

The concrete Bukkit scheduler and chunk baseline belong to `:platform`. Concrete JSON objects,
stores, migrations, and writers belong to `:storage:json`. Core discovers a
typed storage provider during startup and works only through its storage contracts. Core does not
construct a concrete storage implementation or import direct NMS, CraftBukkit, Paper-only APIs, or
optional-plugin implementations.

## Lifecycle

API access is valid only after AtlasFactions enables successfully and before it begins shutdown.
Calling either manager outside that interval throws a descriptive `IllegalStateException`.
Consumers must declare AtlasFactions as a plugin dependency or soft dependency and must not call
the API from their own static initialization.

The Core plugin bootstrap selects the configured storage provider and injects the store contracts during startup. Manager
construction loads the store once. Shutdown removes the active singleton before the final save, so
new lookups cannot race with teardown. A failure in one shutdown save is logged without preventing
the remaining stores and platform services from shutting down.

## Lookup behavior

- `Factions` keeps factions indexed by ID and by a normalized tag. Tag matching ignores case,
  Bukkit color codes, and non-alphanumeric punctuation. The tag index repairs itself if an existing
  faction is renamed through the live object.
- A missing faction ID resolves to Wilderness, preserving existing behavior. A missing tag returns
  `null`.
- `FPlayers` indexes players by their UUID string. Player and offline-player overloads delegate to
  that canonical ID lookup. An unknown non-null ID is created once through the active store and
  cached.
- Null player, offline-player, and ID inputs return `null`.
- Manager collection methods return snapshots; callers cannot mutate a manager by clearing a
  returned collection.
- Faction membership remains indexed by each live faction, and board claims remain indexed by the
  existing board map.

## Thread ownership

Manager maps allow concurrent lookup and snapshot creation. This does not make live `Faction`,
`FPlayer`, Bukkit objects, or multi-step gameplay mutations thread-safe. Gameplay mutation remains
owned by the server thread until a platform scheduler contract explicitly says otherwise. Storage
work may receive a snapshot for asynchronous I/O; it must not mutate live objects from an I/O
thread.

## Compatibility gates

The established manager surface is locked by a 379-line binary-signature baseline. The test records public and
protected fields, constructors, methods, generic parameter types, return types, and modifiers for
the four supported entry types. A change fails verification until it is reviewed under the public
API policy.

Additional gates verify that:

- every class in the core JAR uses Java 8 class-file version 52;
- core contains no direct NMS, CraftBukkit, Paper-only, or optional-integration imports;
- core owns the plugin entry point, baseline gameplay, and manager classes;
- both distribution artifacts contain the supported managers and plugin resources;
- both Legacy and Modern project graphs depend on the same core project.

These structural checks are not a Minecraft-version certification. Exact server support still
requires the real-server matrix described in `compatibility.md` and `testing.md`.
