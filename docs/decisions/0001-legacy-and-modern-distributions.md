# ADR-0001: Legacy and Modern Distributions

## Status

Accepted on 2026-08-31.

## Context

AtlasFactions intends to support Minecraft 1.8.8 and later server lines. Those lines span
incompatible Java runtimes, Bukkit API eras, material models, NMS revisions, and runtime mappings.
A single unrestricted artifact would either prevent legacy startup or force every project to the
oldest language and implementation constraints.

## Decision

Build Legacy and Modern server JARs from one shared core. Keep distribution-specific code at the
platform and compatibility edges. Allow an additional distribution later if a new runtime or
mapping boundary requires it.

## Consequences

- Core gameplay changes are shared by both outputs.
- Server owners must select the correct artifact.
- The build and CI must verify both outputs.
- Distribution metadata and Java targets may differ.
- Feature differences require explicit capability and compatibility documentation.
