package com.massivecraft.factions.storage.json;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class VersionedJsonFile<T> {

    public static final int CURRENT_FORMAT_VERSION = 1;

    private static final Logger LOGGER = Logger.getLogger(VersionedJsonFile.class.getName());
    private static final ConcurrentMap<String, Lock> FILE_LOCKS = new ConcurrentHashMap<>();

    final File file;
    final File backupFile;
    private final File corruptFile;
    private final Gson gson;
    private final Type dataType;
    private final Supplier<T> defaultSupplier;
    private final Consumer<T> dataProcessor;
    private final int currentFormatVersion;
    private final Map<Integer, JsonDataMigration> migrations;
    final Lock fileLock;

    public VersionedJsonFile(File file, Gson gson, Type dataType, Supplier<T> defaultSupplier,
                             Consumer<T> dataProcessor) {
        this(file, gson, dataType, defaultSupplier, dataProcessor, CURRENT_FORMAT_VERSION,
                Collections.<Integer, JsonDataMigration>emptyMap());
    }

    public VersionedJsonFile(File file, Gson gson, Type dataType, Supplier<T> defaultSupplier,
                             Consumer<T> dataProcessor, int currentFormatVersion,
                             Map<Integer, JsonDataMigration> migrations) {
        this.file = Objects.requireNonNull(file, "file").getAbsoluteFile();
        this.backupFile = new File(this.file.getPath() + ".bak");
        this.corruptFile = new File(this.file.getPath() + ".corrupt");
        this.gson = Objects.requireNonNull(gson, "gson");
        this.dataType = Objects.requireNonNull(dataType, "dataType");
        this.defaultSupplier = Objects.requireNonNull(defaultSupplier, "defaultSupplier");
        this.dataProcessor = Objects.requireNonNull(dataProcessor, "dataProcessor");

        if (currentFormatVersion < 1) {
            throw new IllegalArgumentException("currentFormatVersion must be at least 1");
        }

        this.currentFormatVersion = currentFormatVersion;
        this.migrations = Collections.unmodifiableMap(new HashMap<>(
                Objects.requireNonNull(migrations, "migrations")
        ));
        this.fileLock = FILE_LOCKS.computeIfAbsent(normalizedPath(this.file), ignored -> new ReentrantLock());
    }

    public T load() {
        fileLock.lock();

        try {
            checkStoragePaths();

            if (!file.exists()) {
                if (backupFile.exists()) {
                    return recoverFromBackup(null);
                }

                return defaultValue();
            }

            byte[] live = read(file);
            try {
                return decode(live, file);
            } catch (UnsupportedJsonFormatException ex) {
                throw ex;
            } catch (JsonStorageException ex) {
                return recoverFromBackup(ex);
            }
        } finally {
            fileLock.unlock();
        }
    }

    T defaultValue() {
        T value = defaultSupplier.get();
        if (value != null) dataProcessor.accept(value);
        return value;
    }

    public void save(T data) {
        savePrepared(prepareSave(data));
    }

    /**
     * Creates a detached, validated byte snapshot before disk IO is dispatched.
     */
    public byte[] prepareSave(T data) {
        byte[] prepared = encode(data);
        return Arrays.copyOf(prepared, prepared.length);
    }

    /**
     * Writes a previously prepared snapshot without reading the original live object graph.
     */
    public void savePrepared(byte[] preparedData) {
        Objects.requireNonNull(preparedData, "preparedData");
        byte[] replacement = Arrays.copyOf(preparedData, preparedData.length);

        fileLock.lock();

        try {
            prepareReplacement(replacement);
            writeReplacement(file, replacement);
        } finally {
            fileLock.unlock();
        }
    }

    public boolean hasStoredData() {
        fileLock.lock();

        try {
            return file.exists() || backupFile.exists() || corruptFile.exists();
        } finally {
            fileLock.unlock();
        }
    }

    void checkStoragePaths() {
        requireRegularFileOrMissing(file, "live JSON path");
        requireRegularFileOrMissing(backupFile, "JSON backup path");
        if (!file.exists() && !backupFile.exists() && corruptFile.exists()) {
            throw new JsonStorageException("Only quarantined JSON data remains. Restore or inspect " + corruptFile);
        }
    }

    private T recoverFromBackup(JsonStorageException liveFailure) {
        if (!backupFile.exists()) {
            throw failureWithoutBackup(liveFailure);
        }

        try {
            byte[] backup = read(backupFile);
            T recovered = decode(backup, backupFile);

            if (file.isFile()) quarantineLiveFile();
            writeReplacement(file, backup);

            LOGGER.log(Level.WARNING, "Recovered {0} from validated backup {1}",
                    new Object[] {file.getName(), backupFile.getName()});
            return recovered;
        } catch (UnsupportedJsonFormatException ex) {
            throw ex;
        } catch (JsonStorageException ex) {
            JsonStorageException failure = new JsonStorageException(
                    "Neither the live JSON file nor its backup could be loaded: " + file,
                    liveFailure != null ? liveFailure : ex
            );

            if (liveFailure != null) failure.addSuppressed(ex);
            throw failure;
        }
    }

    private JsonStorageException failureWithoutBackup(JsonStorageException liveFailure) {
        if (liveFailure != null) {
            return new JsonStorageException(
                    "JSON file is invalid and no recovery backup exists: " + file,
                    liveFailure
            );
        }

        return new JsonStorageException("JSON file is missing and no recovery backup exists: " + file);
    }

    private byte[] encode(T data) {
        if (data == null) {
            throw new JsonStorageException("Cannot save null JSON data: " + file);
        }

        try {
            JsonElement dataTree = gson.toJsonTree(data, dataType);
            T preparedData = deserialize(dataTree, file);
            dataProcessor.accept(preparedData);

            JsonObject document = new JsonObject();
            document.addProperty("formatVersion", currentFormatVersion);
            document.add("data", gson.toJsonTree(preparedData, dataType));

            byte[] encoded = gson.toJson(document).getBytes(StandardCharsets.UTF_8);
            decode(encoded, file);
            return encoded;
        } catch (JsonStorageException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new JsonStorageException("Failed to serialize JSON data for " + file, ex);
        }
    }

    T decode(byte[] content, File source) {
        try {
            JsonElement root = new JsonParser().parse(new String(content, StandardCharsets.UTF_8));

            if (root == null || root.isJsonNull()) {
                throw new JsonStorageException("JSON document contains no data: " + source);
            }

            int sourceVersion = 0;
            JsonElement data = root;

            if (isEnvelope(root)) {
                JsonObject document = root.getAsJsonObject();
                sourceVersion = parseFormatVersion(document.get("formatVersion"), source);
                data = document.get("data");

                if (data == null || data.isJsonNull()) {
                    throw new JsonStorageException("JSON document has null data: " + source);
                }
            }

            if (sourceVersion > currentFormatVersion) {
                throw new UnsupportedJsonFormatException(
                        "JSON format " + sourceVersion + " is newer than supported format "
                                + currentFormatVersion + ": " + source
                );
            }

            JsonElement migrated = migrate(data, sourceVersion, source);
            T result = deserialize(migrated, source);
            dataProcessor.accept(result);
            return result;
        } catch (UnsupportedJsonFormatException ex) {
            throw ex;
        } catch (JsonStorageException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new JsonStorageException("Failed to parse JSON file: " + source, ex);
        }
    }

    private JsonElement migrate(JsonElement input, int sourceVersion, File source) {
        JsonElement migrated = JsonTreeCopier.copy(input);

        for (int version = sourceVersion; version < currentFormatVersion; version++) {
            JsonDataMigration migration = migrations.get(version);

            if (migration == null) {
                if (version == 0) continue;

                throw new JsonStorageException(
                        "No JSON migration exists from format " + version + " for " + source
                );
            }

            migrated = migration.migrate(migrated);

            if (migrated == null || migrated.isJsonNull()) {
                throw new JsonStorageException(
                        "JSON migration from format " + version + " produced no data for " + source
                );
            }
        }

        return migrated;
    }

    private T deserialize(JsonElement data, File source) {
        T result = gson.fromJson(data, dataType);

        if (result == null) {
            throw new JsonStorageException("JSON data could not be deserialized: " + source);
        }

        return result;
    }

    private void prepareReplacement(byte[] replacement) {
        checkStoragePaths();
        decode(replacement, file);
        if (!file.exists()) return;

        byte[] current = read(file);

        try {
            decode(current, file);
        } catch (UnsupportedJsonFormatException ex) {
            throw ex;
        } catch (JsonStorageException ex) {
            quarantineLiveFile();
            LOGGER.log(Level.WARNING, "Quarantined invalid JSON file before saving replacement: {0}",
                    corruptFile.getName());
            return;
        }

        writeReplacement(backupFile, current);
    }

    void quarantineLiveFile() {
        try {
            moveReplace(file.toPath(), corruptFile.toPath());
        } catch (IOException ex) {
            throw new JsonStorageException("Failed to quarantine invalid JSON file: " + file, ex);
        }
    }

    static void writeReplacement(File target, byte[] content) {
        File temporary = new File(target.getPath() + ".tmp");
        try {
            writeTemporary(temporary, content);
            publish(temporary, target);
        } finally {
            discardTemporary(temporary);
        }
    }

    static void writeTemporary(File temporary, byte[] content) {
        File parent = temporary.getAbsoluteFile().getParentFile();

        if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new JsonStorageException("Failed to create JSON storage directory: " + parent);
        }

        if (Files.isSymbolicLink(temporary.toPath())) {
            throw new JsonStorageException("Refusing to write through a temporary JSON symlink: " + temporary);
        }
        requireRegularFileOrMissing(temporary, "temporary JSON path");

        try (FileOutputStream output = new FileOutputStream(temporary)) {
            output.write(content);
            output.flush();
            output.getFD().sync();
        } catch (IOException ex) {
            throw new JsonStorageException("Failed to write temporary JSON file: " + temporary, ex);
        }
    }

    static void publish(File temporary, File target) {
        try {
            moveReplace(temporary.toPath(), target.toPath());
        } catch (IOException ex) {
            throw new JsonStorageException("Failed to replace JSON file safely: " + target, ex);
        }
    }

    static void discardTemporary(File temporary) {
        if (!temporary.isFile() || Files.isSymbolicLink(temporary.toPath())) return;
        try {
            Files.deleteIfExists(temporary.toPath());
        } catch (IOException ex) {
            LOGGER.log(Level.FINE, "Failed to remove temporary JSON file " + temporary, ex);
        }
    }

    static byte[] read(File source) {
        try {
            return Files.readAllBytes(source.toPath());
        } catch (IOException ex) {
            throw new JsonStorageException("Failed to read JSON file: " + source, ex);
        }
    }

    private static boolean isEnvelope(JsonElement root) {
        if (!root.isJsonObject()) return false;

        JsonObject object = root.getAsJsonObject();
        return object.has("formatVersion") && object.has("data");
    }

    private static int parseFormatVersion(JsonElement value, File source) {
        if (!(value instanceof JsonPrimitive) || !((JsonPrimitive) value).isNumber()) {
            throw new JsonStorageException("JSON formatVersion must be an integer: " + source);
        }

        try {
            BigDecimal number = value.getAsBigDecimal();
            return number.intValueExact();
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new JsonStorageException("JSON formatVersion must be an integer: " + source, ex);
        }
    }

    private static void moveReplace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String normalizedPath(File file) {
        return file.toPath().toAbsolutePath().normalize().toString();
    }

    private static void requireRegularFileOrMissing(File candidate, String description) {
        if (candidate.exists() && !candidate.isFile()) {
            throw new JsonStorageException(description + " is not a regular file: " + candidate);
        }
    }

}
