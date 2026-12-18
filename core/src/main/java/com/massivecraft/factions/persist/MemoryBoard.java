package com.massivecraft.factions.persist;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.persist.store.board.BoardState;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.persist.store.board.MemoryBoardMap;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.RaidClaim;
import com.massivecraft.factions.util.AsciiCompass;
import org.bukkit.ChatColor;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;

public class MemoryBoard extends Board {

    private MemoryBoardMap flocationIds = new MemoryBoardMap();
    private Map<FLocation, RaidClaim> raidClaims = new HashMap<>();

    private final BoardStore store;

    public MemoryBoard(BoardStore store) {
        this.store = store;
    }

    //----------------------------------------------//
    // Persistence
    //----------------------------------------------//

    @Override
    public boolean load() {
        BoardState data = store.load();
        if (data == null) return false;

        fromStoreFormat(data);
        return true;
    }

    @Override
    public void save(boolean sync) {
        store.save(toStoreFormat(), sync);
    }

    @Override
    public void save() {
        save(false);
    }

    // Convert runtime map -> portable map
    protected synchronized BoardState toStoreFormat() {
        Map<String, Map<String, String>> claims = new HashMap<>();
        Map<String, Map<String, RaidClaim>> storedRaidClaims = new HashMap<>();

        for (Map.Entry<FLocation, String> entry : flocationIds.entrySet()) {
            FLocation floc = entry.getKey();
            String factionId = entry.getValue();

            // Wilderness is represented by an absent board entry.
            if (factionId == null || "0".equals(factionId)) continue;

            claims.computeIfAbsent(floc.getWorldName(), w -> new HashMap<>())
                    .put(floc.getCoordString(), factionId);
        }

        for (Map.Entry<FLocation, RaidClaim> entry : raidClaims.entrySet()) {
            FLocation flocation = entry.getKey();
            RaidClaim raidClaim = entry.getValue();

            if (raidClaim == null || !raidClaim.getFactionId().equals(getIdAt(flocation))) continue;

            storedRaidClaims.computeIfAbsent(flocation.getWorldName(), ignored -> new HashMap<>())
                    .put(flocation.getCoordString(), raidClaim);
        }

        return new BoardState(claims, storedRaidClaims);
    }

    // Convert portable map -> runtime map
    protected synchronized void fromStoreFormat(BoardState data) {
        MemoryBoardMap loadedClaims = new MemoryBoardMap();
        Map<FLocation, RaidClaim> loadedRaidClaims = new HashMap<>();

        for (Map.Entry<String, Map<String, String>> worldEntry : data.getClaims().entrySet()) {
            String worldName = worldEntry.getKey();
            Map<String, String> coords = worldEntry.getValue();
            if (coords == null) continue;

            for (Map.Entry<String, String> claim : coords.entrySet()) {
                String coordString = claim.getKey();   // typically "x,z"
                String factionId = claim.getValue();
                if (factionId == null) continue;

                FLocation floc = parseFLocation(worldName, coordString);
                if (floc == null) continue;

                // Use MemoryBoardMap.put to keep its reverse faction index synchronized.
                loadedClaims.put(floc, factionId);
            }
        }

        for (Map.Entry<String, Map<String, RaidClaim>> worldEntry : data.getRaidClaims().entrySet()) {
            String worldName = worldEntry.getKey();
            Map<String, RaidClaim> coords = worldEntry.getValue();
            if (coords == null) continue;

            for (Map.Entry<String, RaidClaim> claim : coords.entrySet()) {
                FLocation flocation = parseFLocation(worldName, claim.getKey());
                RaidClaim raidClaim = claim.getValue();

                if (flocation == null || raidClaim == null) continue;
                if (!raidClaim.getFactionId().equals(loadedClaims.get(flocation))) continue;

                loadedRaidClaims.put(flocation, raidClaim);
            }
        }

        this.flocationIds = loadedClaims;
        this.raidClaims = loadedRaidClaims;
    }

    // Helper to build FLocation from world + "x,z"
    protected FLocation parseFLocation(String world, String coordString) {
        if (coordString == null) return null;

        // Most Factions coord strings are "x,z"
        String[] parts = coordString.split("[, ]+");
        if (parts.length < 2) return null;

        try {
            int x = Integer.parseInt(parts[0].trim());
            int z = Integer.parseInt(parts[1].trim());
            return new FLocation(world, x, z);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
    //----------------------------------------------//
    // Get and Set
    //----------------------------------------------//
    public synchronized String getIdAt(FLocation flocation) {
        String factionId = flocationIds.get(flocation);
        return factionId == null ? "0" : factionId;
    }

    public Faction getFactionAt(FLocation flocation) {
        return Factions.getInstance().getFactionById(getIdAt(flocation));
    }

    public synchronized void setIdAt(String id, FLocation flocation) {
        if (id.equals("0")) {
            removeAt(flocation);
            return;
        }

        String previous = getIdAt(flocation);
        if (id.equals(previous)) {
            clearOwnershipAt(flocation);
        } else if (!"0".equals(previous)) {
            removeAt(flocation);
        }

        flocationIds.put(flocation, id);
    }

    public void setFactionAt(Faction faction, FLocation flocation) {
        setIdAt(faction.getId(), flocation);
    }

    @Override
    public synchronized void removeAt(FLocation flocation) {
        Faction faction = getFactionAt(flocation);
        Region base = faction == null ? null : faction.getBaseRegion();
        if (base != null) base.removeClaim(flocation);
        Iterator<FactionWarp> it = faction == null
                ? Collections.<FactionWarp>emptyList().iterator()
                : faction.getWarps().values().iterator();

        while (it.hasNext()) {
            if (flocation.isInChunk(it.next().getLocation())) {
                it.remove();
            }
        }

        clearOwnershipAt(flocation);
        raidClaims.remove(flocation);
        flocationIds.remove(flocation);
    }

    public synchronized Set<FLocation> getAllClaims(String factionId) {
        return flocationIds.getOwnedLand(factionId);
    }

    public Set<FLocation> getAllClaims(Faction faction) {
        return getAllClaims(faction.getId());
    }

    @Override
    public synchronized RaidClaim getRaidClaim(FLocation flocation) {
        return raidClaims.get(flocation);
    }

    @Override
    public synchronized boolean isRaidClaim(FLocation flocation) {
        return raidClaims.containsKey(flocation);
    }

    @Override
    public synchronized void setRaidClaim(FLocation flocation, RaidClaim raidClaim) {
        Objects.requireNonNull(flocation, "flocation");
        Objects.requireNonNull(raidClaim, "raidClaim");

        if (!raidClaim.getFactionId().equals(getIdAt(flocation))) {
            throw new IllegalArgumentException("Raid claim owner must match the normal board claim owner");
        }

        raidClaims.put(flocation, raidClaim);
    }

    @Override
    public synchronized void removeRaidClaim(FLocation flocation) {
        raidClaims.remove(flocation);
    }

    @Override
    public synchronized Set<FLocation> getRaidClaims(String factionId) {
        Set<FLocation> locations = new HashSet<>();

        for (Map.Entry<FLocation, RaidClaim> entry : raidClaims.entrySet()) {
            if (entry.getValue().getFactionId().equals(factionId)) locations.add(entry.getKey());
        }

        return locations;
    }

    @Override
    public Set<FLocation> getRaidClaims(Faction faction) {
        return getRaidClaims(faction.getId());
    }

    @Override
    public synchronized int removeExpiredRaidClaims(long currentTime) {
        List<FLocation> expired = new ArrayList<>();

        for (Map.Entry<FLocation, RaidClaim> entry : raidClaims.entrySet()) {
            if (entry.getValue().isExpired(currentTime)) expired.add(entry.getKey());
        }

        for (FLocation flocation : expired) {
            RaidClaim raidClaim = raidClaims.get(flocation);

            if (raidClaim != null && raidClaim.getFactionId().equals(getIdAt(flocation))) {
                removeAt(flocation);
            } else {
                raidClaims.remove(flocation);
            }
        }

        return expired.size();
    }

    // not to be confused with claims, ownership referring to further member-specific ownership of a claim
    public void clearOwnershipAt(FLocation flocation) {
        Faction faction = getFactionAt(flocation);
        if (faction != null && faction.isNormal()) {
            faction.clearClaimOwnership(flocation);
        }
    }

    public synchronized void unclaimAll(String factionId) {
        Faction faction = Factions.getInstance().getFactionById(factionId);
        if (faction != null && faction.isNormal()) {
            faction.clearAllClaimOwnership();
            faction.clearWarps();
        }
        clean(factionId);
    }

    public synchronized void unclaimAllInWorld(String factionId, World world) {
        for (FLocation loc : getAllClaims(factionId)) {
            if (loc.getWorldName().equals(world.getName())) {
                removeAt(loc);
            }
        }
    }

    public synchronized void clean(String factionId) {
        Faction faction = Factions.getInstance().getFactionById(factionId);
        if (faction != null && faction.isNormal()) faction.clearBaseRegion();
        flocationIds.removeFaction(factionId);
        raidClaims.entrySet().removeIf(entry -> entry.getValue().getFactionId().equals(factionId));
    }

    // Is this coord NOT completely surrounded by coords claimed by the same faction?
    // Simpler: Is there any nearby coord with a faction other than the faction here?
    public boolean isBorderLocation(FLocation flocation) {
        String factionId = getIdAt(flocation);
        FLocation east = flocation.getRelative(1, 0);
        FLocation west = flocation.getRelative(-1, 0);
        FLocation south = flocation.getRelative(0, 1);
        FLocation north = flocation.getRelative(0, -1);

        return !factionId.equals(getIdAt(east))
                || !factionId.equals(getIdAt(west))
                || !factionId.equals(getIdAt(south))
                || !factionId.equals(getIdAt(north));
    }

    // Is this coord connected to any coord claimed by the specified faction?
    public boolean isConnectedLocation(FLocation flocation, Faction faction) {
        String factionId = faction.getId();
        FLocation east = flocation.getRelative(1, 0);
        FLocation west = flocation.getRelative(-1, 0);
        FLocation south = flocation.getRelative(0, 1);
        FLocation north = flocation.getRelative(0, -1);

        return factionId.equals(getIdAt(east))
                || factionId.equals(getIdAt(west))
                || factionId.equals(getIdAt(south))
                || factionId.equals(getIdAt(north));
    }

    /**
     * Checks if there is another faction within a given radius other than Wilderness. Used for HCF feature that
     * requires a 'buffer' between factions.
     *
     * @param flocation - center location.
     * @param faction   - faction checking for.
     * @param radius    - chunk radius to check.
     * @return true if another Faction is within the radius, otherwise false.
     */
    public boolean hasFactionWithin(FLocation flocation, Faction faction, int radius) {
        String factionId = faction.getId();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x == 0 && z == 0) {
                    continue;
                }

                FLocation relative = flocation.getRelative(x, z);
                Faction other = getFactionAt(relative);

                if (other.isNormal() && !other.getId().equals(factionId)) {
                    return true;
                }
            }
        }
        return false;
    }

    //----------------------------------------------//
    // Cleaner. Remove orphaned foreign keys
    //----------------------------------------------//

    public synchronized void clean() {
        List<FLocation> orphanedClaims = new ArrayList<>();

        for (Map.Entry<FLocation, String> entry : flocationIds.entrySet()) {
            if (!Factions.getInstance().isValidFactionId(entry.getValue())) {
                TL.print(Level.INFO, "Board cleaner removed " + entry.getValue() + " from " + entry.getKey());
                orphanedClaims.add(entry.getKey());
            }
        }

        for (FLocation flocation : orphanedClaims) flocationIds.remove(flocation);

        raidClaims.entrySet().removeIf(entry ->
                !entry.getValue().getFactionId().equals(getIdAt(entry.getKey()))
        );
    }

    //----------------------------------------------//
    // Coord count
    //----------------------------------------------//

    public synchronized int getFactionCoordCount(String factionId) {
        return flocationIds.getOwnedLandCount(factionId);
    }

    public int getFactionCoordCount(Faction faction) {
        return getFactionCoordCount(faction.getId());
    }

    public synchronized int getFactionCoordCountInWorld(Faction faction, String worldName) {
        return flocationIds.getOwnedLandCount(faction.getId(), worldName);
    }

    //----------------------------------------------//
    // Map generation
    //----------------------------------------------//

    /**
     * The map is relative to a coord and a faction north is in the direction of decreasing x east is in the direction
     * of decreasing z
     */
    public ArrayList<AtlasMessage> getMap(FPlayer fplayer, FLocation flocation, double inDegrees) {
        Faction faction = fplayer.getFaction();
        ArrayList<AtlasMessage> ret = new ArrayList<>();
        Faction factionLoc = getFactionAt(flocation);
        String mapTitle = "(" + flocation.getCoordString() + ") " + factionLoc.getTag(fplayer);
        ret.add(new AtlasMessage(
                ChatColor.DARK_GRAY + FactionsPlugin.getInstance().getTextUtil().titleize(mapTitle)
        ));
        int buffer = AtlasConfig.getInstance().getFaction().getWorldBorderBuffer() - 1;

        ArrayList<String> asciiCompass = AsciiCompass.getAsciiCompass(
                inDegrees,
                ChatColor.GREEN,
                ChatColor.LIGHT_PURPLE.toString()
        );

        int halfWidth = Conf.mapWidth / 2;
        // Use player's value for height
        int halfHeight = fplayer.getMapHeight() / 2;
        FLocation topLeft = flocation.getRelative(-halfWidth, -halfHeight);
        int width = halfWidth * 2 + 1;
        int height = halfHeight * 2 + 1;

        if (Conf.showMapFactionKey) {
            height--;
        }

        Map<String, Character> factionKeys = new HashMap<>();
        int characterIndex = 0;

        for (int dz = 0; dz < height; dz++) {
            AtlasMessage row = new AtlasMessage("");

            if (dz < 3) {
                row.then(asciiCompass.get(dz));
            }
            for (int dx = (dz < 3 ? 6 : 3); dx < width; dx++) {
                if (dx == halfWidth && dz == halfHeight) {
                    row.then("+").color(ChatColor.AQUA).tooltip(TL.CLAIM_YOUAREHERE.toString());
                } else {
                    FLocation flocationHere = topLeft.getRelative(dx, dz);
                    Faction factionHere = getFactionAt(flocationHere);
                    Relation relation = fplayer.getRelationTo(factionHere);
                    if (flocationHere.isOutsideWorldBorder(buffer)) {
                        row.then("-").color(ChatColor.BLACK).tooltip(TL.CLAIM_MAP_OUTSIDEBORDER.toString());
                    } else if (factionHere.isWilderness()) {
                        row.then("-").color(Conf.colorWilderness);
                        if (PermissableAction.CLAIM.assertAccess(fplayer)) {
                            row.tooltip(TL.CLAIM_CLICK_TO_CLAIM.toString(
                                            new Refactor("<x>", dx + topLeft.getX()),
                                            new Refactor("<z>", dz + topLeft.getZ())
                                    ))
                                    .command(String.format(
                                            "/f claimat %s %d %d true",
                                            flocation.getWorldName(),
                                            dx + topLeft.getX(),
                                            dz + topLeft.getZ()
                                    ));
                        }
                    } else if (factionHere.isSafeZone()) {
                        row.then("+").color(Conf.colorSafezone).tooltip(oneLineToolTip(factionHere, fplayer));
                    } else if (factionHere.isWarZone()) {
                        row.then("+").color(Conf.colorWar).tooltip(oneLineToolTip(factionHere, fplayer));
                    } else if (factionHere == faction
                            || factionHere == factionLoc
                            || relation.isAtLeast(Relation.ALLY)
                            || (Conf.showNeutralFactionsOnMap && relation.equals(Relation.NEUTRAL))
                            || (Conf.showEnemyFactionsOnMap && relation.equals(Relation.ENEMY))) {
                        String factionTag = factionHere.getTag();
                        Character factionKey = factionKeys.get(factionTag);
                        if (factionKey == null) {
                            factionKey = Conf.mapKeyChrs[Math.min(
                                    characterIndex++,
                                    Conf.mapKeyChrs.length - 1
                            )];
                            factionKeys.put(factionTag, factionKey);
                        }

                        if (factionHere.getId().equals(faction.getId()) && faction.isInsideBaseRegion(flocationHere)) {
                            row.then(String.valueOf(factionKey))
                                    .color(ChatColor.GOLD)
                                    .tooltip(oneLineToolTip(factionHere, fplayer));
                            continue;
                        }

                        row.then(String.valueOf(factionKey))
                                .color(factionHere.getColorTo(faction))
                                .tooltip(oneLineToolTip(factionHere, fplayer));

                    } else {
                        row.then("-").color(ChatColor.GRAY);
                    }
                }
            }
            ret.add(row);
        }

        if (Conf.showMapFactionKey) {
            AtlasMessage fRow = new AtlasMessage("");
            for (String key : factionKeys.keySet()) {
                fRow.then(String.format("%s: %s ", factionKeys.get(key), key)).color(ChatColor.GRAY);
            }
            ret.add(fRow);
        }

        return ret;
    }

    //----------------------------------------------//
    // Map generation
    //----------------------------------------------//

    private List<String> oneLineToolTip(Faction faction, FPlayer to) {
        return Arrays.asList(faction.describeTo(to));
    }

}
