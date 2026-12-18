# Release and Live-Server Validation

## Status

Build and test the current source before publishing versioned JARs. An earlier build completed a Spigot 1.16.5 smoke run. The community candidate still needs its own exact-server results.

## Source archive

Run the packaging script with Python 3.8 or later from a source checkout.

~~~sh
python3 scripts/package-source.py
~~~

The script writes build/public/AtlasFactions-source.zip from the public source, resource, documentation and wrapper inputs. It preserves the executable wrapper and uses fixed archive timestamps. Initialize a fresh public repository from the extracted files when the development repository has private history.

Run `python3 scripts/test_source_package.py` after packaging to check the archive, wrapper permissions, command test data and printable guide. This separate check uses Poppler's `pdftotext` on your PATH. The Gradle build and packaging script do not require Poppler.

Extract the ZIP into an empty directory and run `./gradlew checkModern` from the extracted `AtlasFactions` directory. To verify the wiki from those same files, run `npm ci --ignore-scripts` and `npm run docs:check` with [Node.js 22](contributing.md#preview-the-wiki). This checks the source references, production site and local links independently of Gradle.

## Server-free release gate

Run the complete release-candidate gate from the repository root:

```text
bash ./gradlew clean releaseCheck --console=plain
```

The task builds and tests every project, verifies dependency and source boundaries, checks the
public API baseline, scans Legacy and Modern bytecode and contents, and writes these files:

```text
build/libs/AtlasFactions-Legacy-<version>.jar
build/libs/AtlasFactions-Legacy-<version>.jar.sha256
build/libs/AtlasFactions-Modern-<version>.jar
build/libs/AtlasFactions-Modern-<version>.jar.sha256
build/libs/AtlasGateway-<version>.jar
build/libs/AtlasGateway-<version>.jar.sha256
```

The checksum files use the standard `SHA-256  filename` form and can travel beside release
artifacts. A passing server-free gate proves the build boundaries; it does not certify a server.

## Artifact selection

- Use **Legacy** only for a certified exact Legacy revision. The initial direct adapters are
  `1.8.8`, `1.12.2`, and `1.16.5`; intermediate NMS revisions are deliberately rejected.
- Use **Modern** for `1.17.1` and newer certification targets. Paper-specific behavior is selected
  only for a recognized Paper lineage; plain Spigot uses the Core-owned Bukkit fallback.
- Do not install both AtlasFactions distributions on one server.
- See [build dependencies](dependencies.md) for optional adapter inputs.

## Administrator diagnostics

`/f version` remains the short player-facing response. `/f health` is the administrator report and
requires `factions.health`, which defaults to operators and is included in `factions.kit.admin`.

The health report contains only safe operational data:

- lifecycle, distribution, adapter, Minecraft, Java, and NMS revision;
- selected storage backend, JSON format, pending writes, and in-memory record counts;
- scheduled work and managed queue counts;
- required and optional platform capabilities; and
- status, dependency version, adapter, and safe detail for each implemented integration.

Missing optional plugins are normal. Failed, unsupported, or uninitialized integrations make the
report `DEGRADED`; a broken required runtime or storage component makes it `UNHEALTHY`. Report
generation failures are logged and return a short administrator-safe error.

## Required live-server inputs

One smoke-test invocation needs:

1. An absolute path to a runnable Spigot or Paper server JAR for one exact target.
2. A Java executable supported by that server release.
3. Explicit confirmation that the Minecraft EULA has been accepted.
4. The matching AtlasFactions distribution, unless the default Modern artifact is intended.

The baseline JSON test needs no MySQL, Redis, optional plugin, or permanent server directory. The
harness creates a unique directory under `build/server-smoke`, runs two startup/save/shutdown
cycles, and retains all logs and generated data.

Modern example:

```text
bash ./gradlew serverSmokeTest --console=plain \
  -Patlas.serverJar=/absolute/path/to/paper.jar \
  -Patlas.serverJava=/absolute/path/to/java \
  -Patlas.acceptMinecraftEula=true
```

Legacy example:

```text
bash ./gradlew serverSmokeTest --console=plain \
  -Patlas.serverJar=/absolute/path/to/spigot.jar \
  -Patlas.serverJava=/absolute/path/to/java \
  -Patlas.pluginJar=/absolute/path/to/AtlasFactions-Legacy-<version>.jar \
  -Patlas.acceptMinecraftEula=true
```

Optional-integration certification is a later matrix layer. It also requires the real server
plugin JARs and versions being claimed; checksum-locked compile inputs alone do not prove runtime
behavior.

## Recorded result

For every target, retain the generated smoke directory and record the server implementation,
exact Minecraft/server build, Java version, Atlas artifact checksum, result, and any expected
degraded capability. A compatibility row becomes certified only after this evidence exists.

| Target | Runtime | Distribution and artifact | Result | Remaining work |
| --- | --- | --- | --- | --- |
| Spigot 1.16.5 build `3096a-Spigot-9fb885e-af1a232` | Azul Java 16.0.2 | Legacy, direct `v1_16_R3`, SHA-256 `bedfc1eabf4aaeb8f96f384756f53a4aa55e340d0f7ee53eb80870d6f5a601d9` | Two startup, health, JSON save, restart, reload, and shutdown cycles passed | Representative gameplay and optional integrations |

The isolated run expectedly reported unavailable Legacy action-bar and equipment-packet
capabilities, plus absent optional plugins. Those degraded optional capabilities did not affect
the required smoke sequence and are not silently treated as implemented.
