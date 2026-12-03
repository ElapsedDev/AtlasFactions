package com.massivecraft.factions.persist.store.board;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import com.massivecraft.factions.structure.RaidClaim;

import java.io.File;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class JSONBoardStore implements BoardStore {

    private static final Type CLAIMS_TYPE = new TypeToken<Map<String, Map<String, String>>>(){}.getType();
    private static final Type RAID_CLAIMS_TYPE =
            new TypeToken<Map<String, Map<String, RaidClaim>>>(){}.getType();

    private final String claimsFileKey;
    private final String raidClaimsFileKey;
    private final OrderedJsonWriter writer;
    private final VersionedJsonFile<Map<String, Map<String, String>>> claimsStorage;
    private final VersionedJsonFile<Map<String, Map<String, RaidClaim>>> raidClaimsStorage;

    public JSONBoardStore(File file, Gson gson) {
        this(file, raidClaimsFile(file), gson, null);
    }

    public JSONBoardStore(File file, Gson gson, OrderedJsonWriter writer) {
        this(file, raidClaimsFile(file), gson, writer);
    }

    JSONBoardStore(File claimsFile, File raidClaimsFile, Gson gson, OrderedJsonWriter writer) {
        this.claimsFileKey = claimsFile.getAbsolutePath();
        this.raidClaimsFileKey = raidClaimsFile.getAbsolutePath();
        this.writer = writer;
        this.claimsStorage = new VersionedJsonFile<>(
                claimsFile,
                gson,
                CLAIMS_TYPE,
                HashMap::new,
                JSONBoardStore::validateClaims
        );
        this.raidClaimsStorage = new VersionedJsonFile<>(
                raidClaimsFile,
                gson,
                RAID_CLAIMS_TYPE,
                HashMap::new,
                JSONBoardStore::validateRaidClaims
        );
    }

    @Override
    public BoardState load() {
        return new BoardState(claimsStorage.load(), raidClaimsStorage.load());
    }

    @Override
    public void save(BoardState data, boolean sync) {
        if (data == null) throw new JsonStorageException("Cannot save null board state");

        byte[] preparedClaims = claimsStorage.prepareSave(data.getClaims());
        byte[] preparedRaidClaims = raidClaimsStorage.prepareSave(data.getRaidClaims());

        write(claimsFileKey, claimsStorage, preparedClaims, sync);
        write(raidClaimsFileKey, raidClaimsStorage, preparedRaidClaims, sync);
    }

    @Override
    public String name() {
        return "JSON";
    }

    private <T> void write(String fileKey, VersionedJsonFile<T> storage, byte[] prepared, boolean sync) {
        if (writer == null) {
            storage.savePrepared(prepared);
            return;
        }

        writer.write(fileKey, () -> storage.savePrepared(prepared), sync);
    }

    private static File raidClaimsFile(File claimsFile) {
        String name = claimsFile.getName();
        String baseName = name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
        return new File(claimsFile.getAbsoluteFile().getParentFile(), baseName + "-raid-claims.json");
    }

    private static void validateClaims(Map<String, Map<String, String>> data) {
        for (Map.Entry<String, Map<String, String>> worldEntry : data.entrySet()) {
            String world = worldEntry.getKey();
            Map<String, String> claims = worldEntry.getValue();

            validateWorld(world);

            if (claims == null) {
                throw new JsonStorageException("Board storage contains null claims for world " + world);
            }

            for (Map.Entry<String, String> claim : claims.entrySet()) {
                validateClaim(world, claim.getKey(), claim.getValue());
            }
        }
    }

    private static void validateRaidClaims(Map<String, Map<String, RaidClaim>> data) {
        for (Map.Entry<String, Map<String, RaidClaim>> worldEntry : data.entrySet()) {
            String world = worldEntry.getKey();
            Map<String, RaidClaim> claims = worldEntry.getValue();

            validateWorld(world);

            if (claims == null) {
                throw new JsonStorageException("Board storage contains null raid claims for world " + world);
            }

            for (Map.Entry<String, RaidClaim> claim : claims.entrySet()) {
                RaidClaim raidClaim = claim.getValue();

                if (raidClaim == null) {
                    throw new JsonStorageException(
                            "Board storage contains null raid metadata at " + world + ":" + claim.getKey()
                    );
                }

                validateClaim(world, claim.getKey(), raidClaim.getFactionId());

                if (raidClaim.getCreatedAt() < 0L || raidClaim.getExpiresAt() <= raidClaim.getCreatedAt()) {
                    throw new JsonStorageException(
                            "Board storage contains invalid raid claim times at " + world + ":" + claim.getKey()
                    );
                }
            }
        }
    }

    private static void validateWorld(String world) {
        if (world == null || world.trim().isEmpty()) {
            throw new JsonStorageException("Board storage contains an empty world name");
        }
    }

    private static void validateClaim(String world, String coordinates, String factionId) {
        if (coordinates == null || !coordinates.matches("-?\\d+,-?\\d+")) {
            throw new JsonStorageException(
                    "Board storage contains invalid coordinates in world " + world + ": " + coordinates
            );
        }

        if (factionId == null || factionId.trim().isEmpty()) {
            throw new JsonStorageException(
                    "Board storage contains an empty faction id at " + world + ":" + coordinates
            );
        }
    }
}
