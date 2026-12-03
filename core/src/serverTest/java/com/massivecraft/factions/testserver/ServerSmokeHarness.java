package com.massivecraft.factions.testserver;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

public final class ServerSmokeHarness {

    private static final DateTimeFormatter RUN_ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final Set<String> ARGUMENT_NAMES = new HashSet<>(Arrays.asList(
            "server-jar",
            "plugin-jar",
            "work-root",
            "java-executable",
            "eula-accepted",
            "startup-timeout-seconds",
            "shutdown-timeout-seconds",
            "max-memory"
    ));
    private static final List<String> FATAL_LOG_MARKERS = Arrays.asList(
            "Error occurred while enabling Factions",
            "Error occurred while disabling Factions",
            "Could not load plugin",
            "Could not load 'plugins/AtlasFactions.jar'",
            "UnsupportedClassVersionError",
            "NoClassDefFoundError",
            "ExceptionInInitializerError",
            "Plugin attempted to register",
            "generated an exception while executing task"
    );
    private static final List<String> REQUIRED_STORAGE_FILES = Arrays.asList(
            "factions.json",
            "players.json",
            "board.json",
            "faction_actions.json",
            "misc_data.json"
    );

    private ServerSmokeHarness() {
    }

    public static void main(String[] args) throws Exception {
        Configuration configuration = Configuration.fromArgs(args);
        Path runDirectory = createRunDirectory(configuration.workRoot);

        prepareServer(runDirectory, configuration);
        runCycle(runDirectory, configuration, 1);
        verifyStorage(runDirectory.resolve("plugins/Factions"));
        runCycle(runDirectory, configuration, 2);
        verifyStorage(runDirectory.resolve("plugins/Factions"));

        Files.writeString(
                runDirectory.resolve("SMOKE_TEST_PASSED.txt"),
                "AtlasFactions completed two startup, health, save, and shutdown cycles.\n",
                StandardCharsets.UTF_8
        );

        System.out.println("AtlasFactions server smoke test passed.");
        System.out.println("Artifacts: " + runDirectory);
    }

    private static Path createRunDirectory(Path workRoot) throws IOException {
        Files.createDirectories(workRoot);

        String runId = RUN_ID_FORMAT.format(LocalDateTime.now())
                + "-"
                + UUID.randomUUID().toString().substring(0, 8);
        Path runDirectory = workRoot.resolve("run-" + runId);
        Files.createDirectory(runDirectory);
        return runDirectory;
    }

    private static void prepareServer(Path runDirectory, Configuration configuration) throws IOException {
        Path pluginsDirectory = runDirectory.resolve("plugins");
        Files.createDirectories(pluginsDirectory);
        Files.copy(
                configuration.pluginJar,
                pluginsDirectory.resolve("AtlasFactions.jar"),
                StandardCopyOption.REPLACE_EXISTING
        );

        Files.writeString(runDirectory.resolve("eula.txt"), "eula=true\n", StandardCharsets.UTF_8);
        Files.writeString(
                runDirectory.resolve("server.properties"),
                createServerProperties(findAvailablePort()),
                StandardCharsets.UTF_8
        );
        Files.writeString(
                runDirectory.resolve("smoke-test.properties"),
                "serverJar=" + configuration.serverJar + "\n"
                        + "pluginJar=" + configuration.pluginJar + "\n"
                        + "javaExecutable=" + configuration.javaExecutable + "\n",
                StandardCharsets.UTF_8
        );
    }

    private static int findAvailablePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        }
    }

    private static String createServerProperties(int port) {
        return "server-ip=127.0.0.1\n"
                + "server-port=" + port + "\n"
                + "online-mode=false\n"
                + "spawn-protection=0\n"
                + "difficulty=peaceful\n"
                + "gamemode=survival\n"
                + "generate-structures=false\n"
                + "spawn-animals=false\n"
                + "spawn-monsters=false\n"
                + "spawn-npcs=false\n"
                + "view-distance=2\n"
                + "simulation-distance=2\n"
                + "max-tick-time=-1\n"
                + "level-name=smoke_world\n"
                + "motd=AtlasFactions Smoke Test\n";
    }

    private static void runCycle(Path runDirectory, Configuration configuration, int cycle) throws Exception {
        Path logFile = runDirectory.resolve("smoke-cycle-" + cycle + ".log");
        ProcessBuilder processBuilder = new ProcessBuilder(
                configuration.javaExecutable.toString(),
                "-Xms256M",
                "-Xmx" + configuration.maxMemory,
                "-jar",
                configuration.serverJar.toString(),
                "nogui"
        );
        processBuilder.directory(runDirectory.toFile());
        processBuilder.redirectErrorStream(true);

        System.out.println("Starting server smoke cycle " + cycle + "...");

        try (ProcessSession session = new ProcessSession(processBuilder.start(), logFile)) {
            try {
                session.awaitLine(
                        line -> line.contains("Done (") || line.contains("Done "),
                        configuration.startupTimeout,
                        "server ready marker"
                );
                session.awaitLine(
                        line -> line.contains("[Factions] Using storage backend: JSON"),
                        Duration.ofSeconds(15),
                        "AtlasFactions JSON backend marker"
                );
                session.awaitLine(
                        line -> line.contains("Storage check complete."),
                        Duration.ofSeconds(15),
                        "AtlasFactions storage check marker"
                );
                session.assertNoFatalMarkers();

                session.send("f version");
                session.awaitLine(
                        line -> line.contains("AtlasFactions"),
                        Duration.ofSeconds(15),
                        "factions version command response"
                );

                session.send("f health");
                session.awaitLine(
                        line -> line.contains("AtlasFactions Health"),
                        Duration.ofSeconds(15),
                        "factions health command response"
                );

                session.send("f save");
                session.awaitLine(
                        line -> line.contains("Factions saved to disk!"),
                        Duration.ofSeconds(30),
                        "factions save command response"
                );

                session.stop(configuration.shutdownTimeout);
                session.assertNoFatalMarkers();
            } finally {
                session.forceStopIfRunning();
            }
        }
    }

    static void verifyStorage(Path pluginDataDirectory) throws IOException {
        Map<String, JsonObject> storedData = new HashMap<>();

        for (String fileName : REQUIRED_STORAGE_FILES) {
            Path file = pluginDataDirectory.resolve(fileName);
            if (!Files.isRegularFile(file)) {
                throw new IllegalStateException("Missing storage file after shutdown: " + file);
            }
            if (Files.size(file) == 0) {
                throw new IllegalStateException("Empty storage file after shutdown: " + file);
            }

            JsonObject document;
            try {
                document = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                        .getAsJsonObject();
            } catch (RuntimeException ex) {
                throw new IllegalStateException("Invalid JSON storage file after shutdown: " + file, ex);
            }

            if (!document.has("formatVersion")
                    || document.get("formatVersion").getAsInt() != 1
                    || !document.has("data")
                    || !document.get("data").isJsonObject()) {
                throw new IllegalStateException("Invalid storage envelope after shutdown: " + file);
            }

            storedData.put(fileName, document.getAsJsonObject("data"));
        }

        JsonObject factions = storedData.get("factions.json");
        for (String factionId : Arrays.asList("0", "-1", "-2")) {
            if (!factions.has(factionId)) {
                throw new IllegalStateException("Missing system faction " + factionId + " after restart cycle.");
            }
        }
    }

    static String findFatalMarker(List<String> lines) {
        for (String line : lines) {
            for (String marker : FATAL_LOG_MARKERS) {
                if (line.contains(marker)) return line;
            }
        }
        return null;
    }

    static final class Configuration {

        private final Path serverJar;
        private final Path pluginJar;
        private final Path workRoot;
        private final Path javaExecutable;
        private final Duration startupTimeout;
        private final Duration shutdownTimeout;
        private final String maxMemory;

        private Configuration(Map<String, String> arguments) {
            this.serverJar = requiredPath(arguments, "server-jar");
            this.pluginJar = requiredPath(arguments, "plugin-jar");
            this.workRoot = requiredPath(arguments, "work-root");
            this.javaExecutable = requiredPath(arguments, "java-executable");

            if (!Boolean.parseBoolean(arguments.get("eula-accepted"))) {
                throw new IllegalArgumentException("Minecraft EULA acceptance was not confirmed.");
            }

            this.startupTimeout = positiveDuration(arguments, "startup-timeout-seconds");
            this.shutdownTimeout = positiveDuration(arguments, "shutdown-timeout-seconds");
            this.maxMemory = required(arguments, "max-memory");

            if (!maxMemory.matches("[1-9][0-9]*[mMgG]")) {
                throw new IllegalArgumentException("Invalid max-memory value: " + maxMemory);
            }
            if (!Files.isRegularFile(serverJar)) {
                throw new IllegalArgumentException("Server JAR does not exist: " + serverJar);
            }
            if (!Files.isRegularFile(pluginJar)) {
                throw new IllegalArgumentException("Plugin JAR does not exist: " + pluginJar);
            }
            if (!Files.isRegularFile(javaExecutable) || !Files.isExecutable(javaExecutable)) {
                throw new IllegalArgumentException("Java executable is invalid: " + javaExecutable);
            }
        }

        static Configuration fromArgs(String[] args) {
            if (args.length % 2 != 0) {
                throw new IllegalArgumentException("Every smoke-test argument requires a value.");
            }

            Map<String, String> values = new HashMap<>();
            for (int index = 0; index < args.length; index += 2) {
                String argument = args[index];
                if (!argument.startsWith("--")) {
                    throw new IllegalArgumentException("Invalid argument name: " + argument);
                }

                String name = argument.substring(2);
                if (!ARGUMENT_NAMES.contains(name)) {
                    throw new IllegalArgumentException("Unknown argument: " + argument);
                }
                if (values.put(name, args[index + 1]) != null) {
                    throw new IllegalArgumentException("Duplicate argument: " + argument);
                }
            }

            return new Configuration(values);
        }

        private static String required(Map<String, String> arguments, String name) {
            String value = arguments.get(name);
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalArgumentException("Missing --" + name);
            }
            return value;
        }

        private static Path requiredPath(Map<String, String> arguments, String name) {
            return Path.of(required(arguments, name)).toAbsolutePath().normalize();
        }

        private static Duration positiveDuration(Map<String, String> arguments, String name) {
            String value = required(arguments, name);
            try {
                long seconds = Long.parseLong(value);
                if (seconds < 1) throw new NumberFormatException("not positive");
                return Duration.ofSeconds(seconds);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid --" + name + ": " + value, exception);
            }
        }
    }

    private static final class ProcessSession implements AutoCloseable {

        private final Process process;
        private final BufferedWriter input;
        private final BufferedWriter log;
        private final List<String> lines = new ArrayList<>();
        private final Object lineMonitor = new Object();
        private final Thread outputThread;

        ProcessSession(Process process, Path logFile) throws IOException {
            this.process = process;
            this.input = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            this.log = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8);
            this.outputThread = new Thread(this::readOutput, "atlas-server-smoke-output");
            this.outputThread.setDaemon(true);
            this.outputThread.start();
        }

        private void readOutput() {
            try (BufferedReader output = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
            )) {
                String line;
                while ((line = output.readLine()) != null) {
                    synchronized (lineMonitor) {
                        lines.add(line);
                        log.write(line);
                        log.newLine();
                        log.flush();
                        lineMonitor.notifyAll();
                    }
                    System.out.println("[server] " + line);
                }
            } catch (IOException exception) {
                if (process.isAlive()) {
                    synchronized (lineMonitor) {
                        lines.add("Harness output reader failed: " + exception.getMessage());
                        lineMonitor.notifyAll();
                    }
                }
            }
        }

        void send(String command) throws IOException {
            if (!process.isAlive()) {
                throw new IllegalStateException("Cannot send command to a stopped server: " + command);
            }
            input.write(command);
            input.newLine();
            input.flush();
        }

        void awaitLine(Predicate<String> predicate, Duration timeout, String description) throws Exception {
            long deadline = System.nanoTime() + timeout.toNanos();

            synchronized (lineMonitor) {
                while (true) {
                    for (String line : lines) {
                        if (predicate.test(line)) return;
                    }

                    String fatal = findFatalMarker(lines);
                    if (fatal != null) {
                        throw new IllegalStateException("Fatal server output before " + description + ": " + fatal);
                    }
                    if (!process.isAlive()) {
                        throw new IllegalStateException(
                                "Server exited before " + description + ". Exit code: " + process.exitValue()
                                        + "\n" + tail()
                        );
                    }

                    long remaining = deadline - System.nanoTime();
                    if (remaining <= 0) {
                        throw new IllegalStateException("Timed out waiting for " + description + ".\n" + tail());
                    }

                    long waitTime = Math.min(remaining, TimeUnit.MILLISECONDS.toNanos(500));
                    TimeUnit.NANOSECONDS.timedWait(lineMonitor, waitTime);
                }
            }
        }

        void stop(Duration timeout) throws Exception {
            send("stop");
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new IllegalStateException("Server did not stop within " + timeout.getSeconds() + " seconds.");
            }
            outputThread.join(TimeUnit.SECONDS.toMillis(5));
            if (process.exitValue() != 0) {
                throw new IllegalStateException(
                        "Server stopped with exit code " + process.exitValue() + ".\n" + tail()
                );
            }
        }

        void assertNoFatalMarkers() {
            synchronized (lineMonitor) {
                String fatal = findFatalMarker(lines);
                if (fatal != null) {
                    throw new IllegalStateException("Fatal server output detected: " + fatal + "\n" + tail());
                }
            }
        }

        void forceStopIfRunning() throws InterruptedException {
            if (!process.isAlive()) return;

            process.destroy();
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(10, TimeUnit.SECONDS);
            }
        }

        private String tail() {
            int start = Math.max(0, lines.size() - 40);
            return String.join(System.lineSeparator(), lines.subList(start, lines.size()));
        }

        @Override
        public void close() throws Exception {
            forceStopIfRunning();
            try {
                input.close();
            } catch (IOException ignored) {
                // The server may close its input pipe before the harness closes the writer.
            }
            synchronized (lineMonitor) {
                log.close();
            }
        }
    }
}
