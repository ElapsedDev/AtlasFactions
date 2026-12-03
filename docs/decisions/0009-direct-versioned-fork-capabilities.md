# ADR-0009: Direct versioned fork capability layers

## Status

Accepted.

## Context

The Modern Bukkit implementation previously discovered Paper-enhanced methods through reflection.
That hid API ownership, delayed incompatibility until runtime, and added repeated reflective
dispatch to operations such as asynchronous chunk loading and per-player equipment changes.

AtlasFactions must still load safely on plain Spigot and on Paper descendants. It must not call a
method that is absent from the selected server, bundle the server API, or claim that a custom fork
is compatible without a concrete API range. Folia also cannot inherit the Bukkit scheduler because
its region and entity ownership rules require a different platform implementation.

## Decision

- `:compatibility:modern` owns only Minecraft-version behavior. It contains no scheduler, chunk,
  equipment, or Paper-only calls.
- The buildable Java 8 `:platform` project owns the Bukkit scheduler and synchronous chunk baseline
  packaged in both distributions.
- `:platform:paper-v1_17` compiles against the Paper 1.17.1 API and directly owns asynchronous
  chunk loading plus player-head profile application and capture.
- `:platform:paper-v1_18` compiles against the Paper 1.18.2 API and directly owns only per-player
  equipment changes; it does not repeat the 1.17 chunk layer.
- `:platform:folia` compiles against the Folia 1.19.4 API and directly owns global, region, and
  entity scheduling, region-owned chunk loading, and equipment packet delivery.
- The Modern platform registry packages all five providers and applies every matching provider.
  On Paper 1.18+, Bukkit supplies scheduling, Paper 1.17 replaces chunk loading and adds player-head
  profiles, and Paper 1.18 adds equipment sending. Folia composes its dedicated scheduler with the
  Paper profile provider. The compatibility registry still selects exactly one Legacy or Modern
  adapter.
- Provider activation requires both the minimum Minecraft version and an explicitly recognized
  Paper lineage. Paper, Purpur, Pufferfish, Leaf, and other declared descendants receive the
  matching layers. Unknown forks use the safe Bukkit baseline. Folia is never treated as Paper.
- Paper and Folia dependencies remain compile-only and the artifact gates reject bundled server API classes.
- Reflection is not an accepted fork-dispatch mechanism. The source gate requires the owned direct
  calls to remain in their versioned children and rejects those calls in shared code.
- A future custom fork receives a separate versioned Platform child only after its API artifact,
  supported version range, fallback behavior, and tests are available.

## Consequences

Direct calls have normal invocation cost and compile-time API verification. The Modern artifact
contains multiple platform providers and composes their independent capabilities into one runtime,
producing one clear capability report. Plain Spigot remains functional without pretending it supports Paper
packets, and an unrecognized fork loses optional acceleration instead of risking a linkage error.
Folia receives normal direct method calls with synthetic task IDs for the Core cancellation contract;
entity retirement removes its task handle without reflective dispatch or a fake Bukkit task.

Adding a fork API now requires another small project, service entry, additive-selection test,
boundary rule, artifact check, and live certification row. This is intentional overhead: it makes
the support claim explicit and prevents a broad reflective catch-all from masking incompatible
servers.
