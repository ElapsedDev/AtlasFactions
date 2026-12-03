package com.massivecraft.factions.persist.store;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.databases.engine.PersistenceGsonFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class StorageTestSupport {

    private static final String FIXTURE_ROOT = "/fixtures/storage/current/";

    private StorageTestSupport() {
    }

    public static Gson createGson() {
        return PersistenceGsonFactory.createBuilder("Faction Chest").create();
    }

    public static File copyFixture(String fixtureName, Path targetDirectory) throws IOException {
        Path target = targetDirectory.resolve(fixtureName);

        try (InputStream input = StorageTestSupport.class.getResourceAsStream(FIXTURE_ROOT + fixtureName)) {
            if (input == null) {
                throw new IOException("Missing test fixture: " + fixtureName);
            }

            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }

        return target.toFile();
    }

    public static JsonObject readVersionedData(File file) throws IOException {
        String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        JsonObject document = new JsonParser().parse(content).getAsJsonObject();

        assertEquals(1, document.get("formatVersion").getAsInt());
        return document.getAsJsonObject("data");
    }
}
