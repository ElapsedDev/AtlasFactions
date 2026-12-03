# Architecture Decision Records

Architecture decision records preserve why a significant current choice was made. A replacement
record explains any reversed plan; obsolete planning-only records remain available in Git history.

## Records

- [ADR-0001: Legacy and Modern distributions](0001-legacy-and-modern-distributions.md)
- [ADR-0002: Core-owned manager API](0002-core-owned-manager-api.md)
- [ADR-0003: JSON as the standalone default](0003-json-standalone-default.md)
- [ADR-0005: JSON file safety before asynchronous dispatch](0005-json-file-safety-before-async-dispatch.md)
- [ADR-0006: Preserve newer feature data during downgrades](0006-json-downgrade-preservation.md)
- [ADR-0007: Direct versioned NMS modules](0007-direct-versioned-nms-modules.md)
- [ADR-0008: Direct versioned optional-plugin adapters](0008-direct-versioned-integrations.md)
- [ADR-0009: Direct versioned fork capability layers](0009-direct-versioned-fork-capabilities.md)
- [ADR-0010: No private addon loader](0010-no-private-addon-loader.md)

## Template

Each record contains:

```text
Status
Context
Decision
Consequences
```
