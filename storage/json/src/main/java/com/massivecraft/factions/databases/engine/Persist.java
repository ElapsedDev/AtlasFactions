package com.massivecraft.factions.databases.engine;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.store.backend.JSONBackend;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.backend.StorageRuntime;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import lombok.Getter;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.logging.Level;
import java.util.logging.Logger;

// TODO: Give better name and place to differentiate from the entity-orm-ish system in "com.massivecraft.core.persist".

public class Persist implements StorageRuntime {

    @Getter
    private final Gson gson;
    private final File dataDirectory;
    private final OrderedJsonWriter writer;
    private final StorageBackend backend;

    public Persist(File dataDirectory, Logger logger, String factionChestTitle) {
        if (dataDirectory == null) throw new NullPointerException("dataDirectory");
        if (logger == null) throw new NullPointerException("logger");
        if (factionChestTitle == null) throw new NullPointerException("factionChestTitle");

        this.dataDirectory = dataDirectory;
        this.writer = new OrderedJsonWriter(logger);
        this.gson = getGsonBuilder(factionChestTitle).create();
        this.backend = new JSONBackend(dataDirectory, gson, writer);
    }

    private GsonBuilder getGsonBuilder(String factionChestTitle) {
        return PersistenceGsonFactory.createBuilder(factionChestTitle);
    }

    public static String getName(Class<?> clazz) {
        return clazz.getSimpleName().toLowerCase();
    }

    public static String getName(Object o) {
        return getName(o.getClass());
    }

    public static String getName(Type type) {
        return getName(type.getClass());
    }

    // ------------------------------------------------------------ //
    // GET FILE - In which file would we like to store this object?
    // ------------------------------------------------------------ //

    public File getFile(String name) {
        return new File(dataDirectory, name + ".json");
    }

    public File getFile(Class<?> clazz) {
        return getFile(getName(clazz));
    }

    public File getFile(Object obj) {
        return getFile(getName(obj));
    }

    public File getFile(Type type) {
        return getFile(getName(type));
    }


    // NICE WRAPPERS

    public <T> T loadOrSaveDefault(T def, Class<T> clazz) {
        return loadOrSaveDefault(def, clazz, getFile(clazz));
    }

    public <T> T loadOrSaveDefault(T def, Class<T> clazz, String name) {
        return loadOrSaveDefault(def, clazz, getFile(name));
    }

    public <T> T loadOrSaveDefault(T def, Class<T> clazz, File file) {
        T loaded = load(clazz, file);
        if (loaded != null) return loaded;

        TL.print(Level.INFO, "Creating default: " + file.getName());
        save(def, clazz, file, true);
        return def;
    }

    // SAVE

    public boolean save(Object instance) {
        return save(instance, getFile(instance));
    }

    public boolean save(Object instance, boolean sync) {
        return save(instance, getFile(instance), sync);
    }

    public boolean save(Object instance, String name) {
        return save(instance, getFile(name));
    }

    public boolean save(Object instance, File file) {
        return save(instance, file, true);
    }

    public boolean save(Object instance, String name, boolean sync) {
        return save(instance, getFile(name), sync);
    }

    public boolean save(Object instance, File file, boolean sync) {
        if (instance == null) throw new IllegalArgumentException("instance cannot be null");
        save(instance, instance.getClass(), file, sync);
        return true;
    }

    private void save(Object instance, Class<?> type, File file, boolean sync) {
        if (usesStaticFields(type)) {
            VersionedJsonFile<JsonObject> storage = staticStorage(file, type);
            JsonObject snapshot;
            try {
                snapshot = gson.toJsonTree(instance, type).getAsJsonObject();
            } catch (RuntimeException ex) {
                throw new JsonStorageException("Failed to serialize JSON data for " + file, ex);
            }
            savePrepared(file, storage, storage.prepareSave(snapshot), sync);
        } else {
            VersionedJsonFile<Object> storage = storage(file, type);
            savePrepared(file, storage, storage.prepareSave(instance), sync);
        }
    }

    // LOAD BY CLASS

    public <T> T load(Class<T> clazz) {
        return load(clazz, getFile(clazz));
    }

    public <T> T load(Class<T> clazz, String name) {
        return load(clazz, getFile(name));
    }

    public <T> T load(Class<T> clazz, File file) {
        return load((Type) clazz, file);
    }


    // LOAD BY TYPE
    public <T> T load(Type typeOfT, String name) {
        return load(typeOfT, getFile(name));
    }

    public <T> T load(Type typeOfT, File file) {
        if (usesStaticFields(typeOfT)) {
            JsonObject document = staticStorage(file, (Class<?>) typeOfT).load();
            return document == null ? null : gson.fromJson(document, typeOfT);
        }
        return this.<T>storage(file, typeOfT).load();
    }

    private static boolean usesStaticFields(Type type) {
        return type == Conf.class || type == ValueData.class || type == MiscData.class;
    }

    // Deserializing these classes assigns live static fields. Validate individual values in
    // isolation so even a backup check on the writer thread cannot publish an older revision.
    private VersionedJsonFile<JsonObject> staticStorage(File file, Class<?> type) {
        return new VersionedJsonFile<>(file, gson, JsonObject.class, () -> null, document -> {
            for (Field field : type.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (!Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers)
                        || Modifier.isVolatile(modifiers) || field.isSynthetic()) continue;

                if (document.has(field.getName())) {
                    gson.fromJson(document.get(field.getName()), field.getGenericType());
                }
            }
        });
    }

    private <T> VersionedJsonFile<T> storage(File file, Type type) {
        return new VersionedJsonFile<>(file, gson, type, () -> null, ignored -> { });
    }

    private <T> void savePrepared(File file, VersionedJsonFile<T> storage, byte[] prepared,
                                  boolean sync) {
        writer.write(file.getAbsolutePath(), () -> storage.savePrepared(prepared), sync);
    }

    @Override
    public StorageBackend getBackend() {
        return backend;
    }

    @Override
    public String getFormat() {
        return Integer.toString(VersionedJsonFile.CURRENT_FORMAT_VERSION);
    }

    @Override
    public boolean isAccepting() {
        return writer.isAccepting();
    }

    @Override
    public int getPendingWriteCount() {
        return writer.getPendingWriteCount();
    }

    @Override
    public void close() {
        writer.close();
    }
}
