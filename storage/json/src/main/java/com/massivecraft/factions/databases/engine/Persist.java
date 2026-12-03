package com.massivecraft.factions.databases.engine;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.massivecraft.factions.persist.store.backend.JSONBackend;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.backend.StorageRuntime;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.message.TL;
import lombok.Getter;

import java.io.File;
import java.lang.reflect.Type;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

// TODO: Give better name and place to differentiate from the entity-orm-ish system in "com.massivecraft.core.persist".

public class Persist implements StorageRuntime {

    private static final Consumer<Object> NO_OP_PROCESSOR = ignored -> {
    };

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
        VersionedJsonFile<T> storage = storage(file, clazz, () -> def);

        if (!storage.hasStoredData()) {
            TL.print(Level.INFO, "Creating default: " + file.getName());
            savePrepared(file, storage, storage.prepareSave(def), true);
            return def;
        }

        return storage.load();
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

        VersionedJsonFile<Object> storage = storage(file, instance.getClass(), () -> null);
        byte[] prepared = storage.prepareSave(instance);
        savePrepared(file, storage, prepared, sync);

        return true;
    }

    // LOAD BY CLASS

    public <T> T load(Class<T> clazz) {
        return load(clazz, getFile(clazz));
    }

    public <T> T load(Class<T> clazz, String name) {
        return load(clazz, getFile(name));
    }

    public <T> T load(Class<T> clazz, File file) {
        return this.<T>storage(file, clazz, () -> null).load();
    }


    // LOAD BY TYPE
    @SuppressWarnings("unchecked")
    public <T> T load(Type typeOfT, String name) {
        return (T) load(typeOfT, getFile(name));
    }

    @SuppressWarnings("unchecked")
    public <T> T load(Type typeOfT, File file) {
        return (T) storage(file, typeOfT, () -> null).load();
    }

    @SuppressWarnings("unchecked")
    private <T> VersionedJsonFile<T> storage(File file, Type type, Supplier<T> defaultSupplier) {
        return new VersionedJsonFile<>(
                file,
                gson,
                type,
                defaultSupplier,
                (Consumer<T>) NO_OP_PROCESSOR
        );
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
