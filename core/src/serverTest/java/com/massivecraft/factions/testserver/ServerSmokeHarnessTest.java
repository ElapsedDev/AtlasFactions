package com.massivecraft.factions.testserver;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServerSmokeHarnessTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void configurationRequiresExplicitEulaAcceptance() throws Exception {
        Path serverJar = Files.createFile(temporaryDirectory.resolve("server.jar"));
        Path pluginJar = Files.createFile(temporaryDirectory.resolve("plugin.jar"));

        String[] arguments = validArguments(serverJar, pluginJar);
        arguments[9] = "false";

        assertThrows(
                IllegalArgumentException.class,
                () -> ServerSmokeHarness.Configuration.fromArgs(arguments)
        );
    }

    @Test
    void configurationAcceptsExistingArtifactsAndExecutable() throws Exception {
        Path serverJar = Files.createFile(temporaryDirectory.resolve("server.jar"));
        Path pluginJar = Files.createFile(temporaryDirectory.resolve("plugin.jar"));

        assertNotNull(ServerSmokeHarness.Configuration.fromArgs(validArguments(serverJar, pluginJar)));
    }

    @Test
    void storageVerificationRequiresEveryFileAndSystemFaction() throws Exception {
        Path dataDirectory = Files.createDirectories(temporaryDirectory.resolve("Factions"));
        for (String fileName : Arrays.asList(
                "players.json",
                "board.json",
                "faction_actions.json",
                "misc_data.json"
        )) {
            Files.writeString(
                    dataDirectory.resolve(fileName),
                    "{\"formatVersion\":1,\"data\":{}}",
                    StandardCharsets.UTF_8
            );
        }
        Files.writeString(
                dataDirectory.resolve("factions.json"),
                "{\"formatVersion\":1,\"data\":{\"0\":{},\"-1\":{},\"-2\":{}}}",
                StandardCharsets.UTF_8
        );

        assertDoesNotThrow(() -> ServerSmokeHarness.verifyStorage(dataDirectory));

        Files.writeString(dataDirectory.resolve("board.json"), "", StandardCharsets.UTF_8);
        assertThrows(IllegalStateException.class, () -> ServerSmokeHarness.verifyStorage(dataDirectory));
    }

    @Test
    void fatalMarkerDetectionSeparatesNormalWarningsFromStartupFailures() {
        assertNull(ServerSmokeHarness.findFatalMarker(Collections.singletonList(
                "[Factions] No economy integration found. Economy features are disabled."
        )));
        assertNotNull(ServerSmokeHarness.findFatalMarker(Collections.singletonList(
                "Error occurred while enabling Factions"
        )));
    }

    private String[] validArguments(Path serverJar, Path pluginJar) {
        String javaBinary = System.getProperty("os.name").toLowerCase().contains("win")
                ? "java.exe"
                : "java";

        return new String[]{
                "--server-jar", serverJar.toString(),
                "--plugin-jar", pluginJar.toString(),
                "--work-root", temporaryDirectory.resolve("runs").toString(),
                "--java-executable", Path.of(System.getProperty("java.home"), "bin", javaBinary).toString(),
                "--eula-accepted", "true",
                "--startup-timeout-seconds", "300",
                "--shutdown-timeout-seconds", "60",
                "--max-memory", "1024M"
        };
    }
}
