# AtlasFactions Documentation

These documents describe the current architecture and the rules that future changes must preserve.
Historical checkpoint detail belongs in the root [changelog](../CHANGELOG.md) and Git history, not
in parallel baseline or completed-phase documents.

## Start here

- [Feature handbook](features.md) — individual command modules, menu controls, and server settings. [Browse the sidebar](SUMMARY.md). [Printable PDF](AtlasFactions-Feature-Guide.pdf)
- [AtlasGateway](gateway.md) — setup, API keys, developer reference and Discord notifications.
- [Architecture](architecture.md) — module ownership and dependency direction.
- [Build system](build-system.md) — projects, Java targets, commands, and verification gates.
- [Configuration](configuration.md) — YAML ownership, memory-backed settings, defaults, and reloads.
- [Testing](testing.md) — server-free coverage and optional live-server validation.
- [Release](release.md) — artifact selection, checksums, and release procedure.
- [Roadmap](roadmap.md) — current work and optional future infrastructure.

## Runtime contracts

- [Core API](core-api.md) — supported manager entry points and lifecycle rules.
- [Compatibility](compatibility.md) — Minecraft-version and distribution support.
- [Integrations](integrations.md) — optional-plugin adapters and failure behavior.
- [Storage](storage.md) — JSON persistence and planned network storage.
- [Threading](threading.md) — Bukkit, Folia, region, entity, and asynchronous ownership.
- [Failure policy](failure-policy.md) — fail-fast, fail-closed, and degraded behavior.
- [Configured tags](tags.md) — tag parsing and rendering.

## Development rules

- [Dependency management](dependencies.md) — repositories, local JARs, and shading.
- [Java style](STYLE.md) — formatting, naming, and compatibility conventions.
- [Architecture decisions](decisions/README.md) — durable design decisions and their reasoning.

Every material change updates `CHANGELOG.md` and the relevant current document. Public contract
changes update `core-api.md` and its signature tests; storage changes update `storage.md` and add
migration coverage; asynchronous changes update `threading.md`. Compatibility claims require an
exact server test and are never inferred from compilation alone.
