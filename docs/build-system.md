# Build System

## Project layout

The root project coordinates the build and contains no plugin source.

| Project | Responsibility | Bytecode |
| --- | --- | ---: |
| `:commons` | Dependency-free utilities and shared sync signatures | Java 8 |
| `:gateway` | Optional standalone HTTP service and webhook delivery | Java 17 |
| `:core` | Gameplay, managers, commands, listeners, menus, configuration, and contracts | Java 8 |
| `:platform` | Bukkit scheduler and synchronous chunk baseline | Java 8 |
| `:platform:paper-v1_17` | Paper async chunks and player profiles | Java 17 |
| `:platform:paper-v1_18` | Paper equipment updates | Java 17 |
| `:platform:folia` | Folia global, region, and entity scheduling | Java 17 |
| `:compatibility:legacy` | Legacy materials, heights, particles, and exact NMS selection | Java 8 |
| `:compatibility:modern` | Modern Bukkit version behavior | Java 17 |
| `:nms:*` | Direct adapters for `v1_8_R3`, `v1_12_R1`, and `v1_16_R3` | Java 8 |
| `:integrations:*` | Direct optional-plugin adapters | Java 8 |
| `:storage:json` | JSON stores, migrations, backups, and ordered writes | Java 8 |
| `:distribution:legacy` | Legacy shaded server plugin | Java 8 |
| `:distribution:modern` | Modern shaded server plugin | Java 17 |

Coordinator projects such as `:compatibility`, `:integrations`, `:nms`, `:storage`, and
`:distribution` contain no source. Project names have one source of truth in `settings.gradle` and
are reused by the root graph verification.

Core and the WorldGuard 7 adapter use a newer compiler to read current dependency metadata while
still emitting Java 8 bytecode. Each Legacy class is checked for class-file version 52; every
Modern class is checked for version 61 or older.

## Commands

Run the wrapper from the repository root.

```text
# Normal development gate
./gradlew clean check --console=plain

# Complete full release gate with checksums
./gradlew clean releaseCheck --console=plain

# Build only one distribution
./gradlew :distribution:legacy:shadowJar --console=plain
./gradlew :distribution:modern:shadowJar --console=plain
```

Useful focused tasks:

| Task | Purpose |
| --- | --- |
| `checkModern` | Verify the Modern artifact and its modules without provisioning Legacy NMS |
| `testAll` | Run unit, module, MockBukkit, and server-harness tests |
| `verifyCompatibility` | Run project, dependency, source, bytecode, API, and artifact checks |
| `verifyConfigurationBoundaries` | Reject direct gameplay config access and configured ItemBuilder construction |
| `verifyThreadOwnership` | Reject unmanaged threads, common-pool work, and scheduler bypasses |
| `verifyLegacyApiSurface` | Compile shared Core source against Spigot 1.8.8 |
| `verifyNmsBoundaries` | Reject reflection and cross-revision imports in NMS projects |
| `verifyForkBoundaries` | Keep Paper and Folia calls in their direct projects |
| `verifyIntegrationBoundaries` | Keep optional APIs in their integration projects |
| `serverSmokeTest` | Run the optional two-cycle real-server harness |

## Shared configuration

- Dependency and plugin versions live in `gradle/libs.versions.toml`.
- Repositories live only in `settings.gradle`.
- Java toolchains, encoding, test logging, JUnit, fail-fast behavior, and skipped-test rejection are
  configured once in the root build.
- Each child build file declares only its own dependencies and specialized tasks.
- Local integration JAR checksums live in `gradle/local-dependencies.lock`.
- Distribution projects relocate plugin libraries. The independent gateway JAR bundles Gson and SQLite JDBC.
- Build just the gateway with `./gradlew :gateway:build`.

The build supports Gradle's configuration cache:

```text
./gradlew buildAll --configuration-cache --console=plain
```

## Artifacts

Release outputs are written to:

```text
build/libs/AtlasFactions-Legacy-<version>.jar
build/libs/AtlasFactions-Legacy-<version>.jar.sha256
build/libs/AtlasFactions-Modern-<version>.jar
build/libs/AtlasFactions-Modern-<version>.jar.sha256
build/libs/AtlasGateway-<version>.jar
build/libs/AtlasGateway-<version>.jar.sha256
```

The artifact gates verify plugin metadata, service descriptors, provider isolation, relocated
runtime libraries, Java bytecode, and the absence of server, optional-plugin, and test classes.
See `release.md` for the latest verified result and live-server policy.

## IntelliJ

Open the repository root as a Gradle project and use the checked-in wrapper. Do not import child
projects independently. Generated `build` directories are ignored throughout the project.
