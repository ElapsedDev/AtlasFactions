# Build dependencies

The wrapper runs on JDK 21. Gradle uses Java 8 and 21 toolchains to produce Java 8 Legacy bytecode and a Modern distribution with classes up to Java 17. The target Minecraft server can require a newer runtime.

Public versions are pinned in [the version catalog](https://github.com/ElapsedDev/AtlasFactions/blob/main/gradle/libs.versions.toml). Repository addresses are in [settings.gradle](https://github.com/ElapsedDev/AtlasFactions/blob/main/settings.gradle). Both distributions relocate XSeries, Commons IO and Commons Lang. Bukkit, Paper, Folia, NMS, optional plugins and test libraries are provided separately.

## AtlasGateway

Only the standalone gateway bundles SQLite JDBC and a separate Gson version for strict JSON parsing.
The plugin continues to use the server's Gson. SQLite JDBC includes platform-native libraries and
needs a writable temporary directory where the JVM can load native code. See [attribution](https://github.com/ElapsedDev/AtlasFactions/blob/main/notices/README.md).

## Legacy NMS

Install the three exact Spigot implementations into Maven local using the official BuildTools and a JDK supported by the target revision. Start each build in its own directory. After all three finish, run the Legacy artifact check at the repository root. [Spigot BuildTools instructions](https://www.spigotmc.org/wiki/buildtools/)

~~~sh
java -jar BuildTools.jar --rev 1.8.8
java -jar BuildTools.jar --rev 1.12.2
java -jar BuildTools.jar --rev 1.16.5
~~~

## Additional adapters

The default Gradle profile uses public Maven artifacts, including the pinned EssentialsX 2.21.2 API. The [EssentialsX adapter](integrations.md#essentialsx) is included in both profiles. The external plugin stays separate.

The extended profile adds CombatTagPlus, CoreProtect, PrinterMode, AtlasStacker, AdvancedSpawners, FactionsKore and WorldGuard 6. It also compiles the EssentialsX adapter against the minimum 2.18.0.0 API. Supply the ten matching JARs in the ignored `local-apis/` directory. Filenames and SHA-256 digests are listed in [the lockfile](https://github.com/ElapsedDev/AtlasFactions/blob/main/gradle/local-dependencies.lock).

~~~sh
./gradlew -Patlas.localAdapters=true verifyLocalDependencies verifyModernArtifact
~~~

The optional API inputs are used for compilation and tests. Distributions contain the Atlas adapter classes. Install the corresponding runtime plugins on the Minecraft server when using these features.
