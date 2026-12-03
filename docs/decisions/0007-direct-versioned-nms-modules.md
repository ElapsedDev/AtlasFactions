# ADR-0007: Direct Versioned NMS Modules

## Status

Accepted on 2026-08-31.

## Context

Legacy Minecraft releases do not provide a stable Bukkit API for every operation AtlasFactions
needs, including custom item NBT. A single reflective adapter can discover classes and methods at
runtime, but each invocation loses compile-time checking, adds dispatch overhead, and can hide an
unsupported signature until a live path executes.

The existing AtlasUniversal project demonstrates the intended ownership model: one NMS parent with
version-specific child projects compiled against the matching Spigot implementation artifact.
AtlasFactions needs the same separation while retaining one Core-owned compatibility contract and
its fail-safe startup policy.

## Decision

Create a coordinator project named `:nms` and one child project for every supported exact NMS
revision. Initial certification work begins with:

```text
:nms:nms-v1_8_R3
:nms:nms-v1_12_R1
:nms:nms-v1_16_R3
```

Each child project contains one exact-revision adapter with direct CraftBukkit and NMS imports.
Runtime operations must use normal Java calls. They must not use `Class.forName`,
method-name strings, `Method.invoke`, reflective field access, or a generic reflective NBT adapter.

`:compatibility:legacy` selects the matching exact adapter and depends on the certified NMS
children. An unknown or missing revision fails startup. It must never select an empty adapter or
silently downgrade a required operation. `:distribution:legacy` packages all certified Legacy
children into one server JAR.

Core and shared Bukkit gameplay remain free of CraftBukkit and NMS imports. Modern continues using
public Bukkit, Spigot, and supported Paper capabilities unless a future feature proves that an
exact modern NMS module is necessary.

Spigot implementation artifacts are compile-only inputs. They are generated with BuildTools for
the exact server revisions, are not shaded into AtlasFactions, and must be provisioned in CI before
the NMS modules compile.

## Consequences

- Hot-path NMS operations use direct calls and compile-time type checking.
- Every NMS revision has an explicit project, dependency, implementation, and certification row.
- Adding a Minecraft revision requires a new module rather than editing shared gameplay.
- The Legacy distribution grows by the small amount of adapter bytecode for each certified
  revision.
- BuildTools provisioning becomes a prerequisite for Legacy NMS development and CI.
- The reflective Legacy item-data adapter was removed when the initial direct children were added.
