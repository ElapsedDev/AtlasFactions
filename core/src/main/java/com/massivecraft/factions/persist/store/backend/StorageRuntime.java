package com.massivecraft.factions.persist.store.backend;


import java.io.File;
import java.lang.reflect.Type;

public interface StorageRuntime extends AutoCloseable {

    StorageBackend getBackend();

    String getFormat();

    boolean isAccepting();

    int getPendingWriteCount();

    <T> T loadOrSaveDefault(T defaultValue, Class<T> type);

    <T> T loadOrSaveDefault(T defaultValue, Class<T> type, String name);

    <T> T loadOrSaveDefault(T defaultValue, Class<T> type, File file);

    boolean save(Object instance);

    boolean save(Object instance, boolean sync);

    boolean save(Object instance, String name);

    boolean save(Object instance, File file);

    boolean save(Object instance, String name, boolean sync);

    boolean save(Object instance, File file, boolean sync);

    <T> T load(Class<T> type);

    <T> T load(Class<T> type, String name);

    <T> T load(Class<T> type, File file);

    <T> T load(Type type, String name);

    <T> T load(Type type, File file);

    @Override
    void close();
}
