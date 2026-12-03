# Java Style Guide

## Status

This is the initial AtlasFactions style baseline derived from the current project-owned code and
the compatibility plan. It should be refined with representative examples before an automated
formatter is enforced across legacy or third-party-derived sources.

## Formatting

- Use four spaces for indentation. Do not use tabs.
- Place the opening brace on the declaration line.
- Place one top-level type in each file.
- Use a blank line to separate logical sections, not every individual statement.
- Keep methods focused and prefer guard clauses over deep nesting.
- A single-line guard clause may omit braces when it remains immediately readable.
- Multi-line conditionals and all ambiguous branches use braces.
- Avoid trailing whitespace and keep every text file newline-terminated.
- Prefer lines no longer than 120 characters; split fluent or constructor calls by logical part.

Example:

```java
public FPlayer getByPlayer(Player player) {

    if (player == null) return null;

    return this.players.get(player.getUniqueId());
}
```

## Naming

- Packages are lowercase.
- Types use `UpperCamelCase`.
- Methods and fields use `lowerCamelCase`.
- Constants use `UPPER_SNAKE_CASE`.
- Boolean names describe a true condition: `enabled`, `loaded`, `hasPermission`.
- Use domain names such as `faction`, `fPlayer`, `claim`, and `relation` consistently.
- Avoid unexplained abbreviations outside established names such as NMS, UUID, JSON, and SQL.
- Implementation names describe their responsibility, such as `JSONFactionsStore` or
  `WorldGuardRegionIntegration`.

## Class layout

Use this general order:

1. Constants.
2. Static state.
3. Instance fields.
4. Constructors.
5. Lifecycle and public API methods.
6. Protected methods.
7. Private helpers.
8. Nested types.

Annotations appear directly above the declaration they apply to. Use `@Override` whenever a method
implements or overrides a parent declaration.

## Imports

- Do not use wildcard imports in new or substantially modified code.
- Remove unused imports.
- Group project, external, and Java imports consistently.
- Do not import NMS, CraftBukkit, Paper-only, or optional-plugin types into core.
- Do not expose implementation imports through public API signatures.

## Java compatibility

Shared core and Legacy code use Java 8-compatible syntax while that remains the compatibility
policy. Do not use the following in shared code:

- `var`.
- Records.
- Pattern matching for `instanceof` or `switch`.
- Switch expressions.
- Text blocks.
- `List.of`, `Map.of`, `Set.of`, or other Java 9-or-newer APIs.
- `String.isBlank`.

Modern-only source may use newer language features only when its declared toolchain and minimum
runtime allow them.

## API design

- Preserve established `Factions` and `FPlayers` access patterns.
- Document nullability and lifecycle expectations.
- Do not return mutable internal collections.
- Prefer UUID and stable IDs for stored identity.
- Do not expose memory, JSON, SQL, Redis, NMS, or optional-integration implementations.
- Public API methods receive Javadocs describing thread ownership and persistence effects.

## Collections and performance

- Select collections based on ownership and access pattern, not perceived speed alone.
- Use `HashMap` for normal indexed lookup and `HashSet` for membership.
- Use `EnumMap` and `EnumSet` for closed internal enums.
- Use `ConcurrentHashMap` only for genuinely shared concurrent access.
- Do not perform repeated linear list searches when a maintained index is appropriate.
- Optimize proven hot paths using measurements and tests.

## Errors and logging

- Never leave an empty catch block.
- Do not print directly to standard output in new code; use the project logger.
- Include actionable context without logging secrets.
- Do not use a default return value to hide an unsupported required operation.
- Preserve exception causes when wrapping failures.

## Comments and documentation

- Comments explain intent, invariants, compatibility reasons, or thread ownership.
- Do not comment syntax that is already obvious from the code.
- TODOs include a concrete missing behavior and, when available, a tracking reference.
- Material behavior, API, compatibility, or storage changes update the corresponding document and
  `CHANGELOG.md` in the same change.

## Dependencies

- Prefer repository-resolved, versioned dependencies over untracked local JARs.
- Declare server and optional-plugin APIs as compile-only unless the distribution intentionally
  owns and relocates the library.
- Relocate bundled libraries that could conflict with server plugins.
- Keep versions centralized in Gradle build logic or a version catalog once subprojects exist.
