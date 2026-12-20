package com.massivecraft.factions.persist;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.RecruitmentDirectory;
import com.massivecraft.factions.persist.store.factions.FactionsStore;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryFactions extends Factions {

    protected final ConcurrentHashMap<String, Faction> factions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> factionIdsByTag = new ConcurrentHashMap<>();
    public int nextId = 1;

    private final FactionsStore store;
    private RecruitmentDirectory recruitment;

    public void attachRecruitment(RecruitmentDirectory directory) {
        recruitment = directory;
        directory.reconcile(this);
    }

    public MemoryFactions(FactionsStore store) {
        this.store = Objects.requireNonNull(store, "store");
        load();
    }

    @Override
    public void load() {
        factions.clear();
        factionIdsByTag.clear();

        Map<String, Faction> loaded = store.load();
        if (loaded != null) factions.putAll(loaded);

        // Recalculate nextId safely
        recalcNextId();

        // Ensure special factions always exist + tags/descriptions are correct
        ensureSpecialFactions();
        rebuildTagIndex();
        if (recruitment != null) recruitment.reconcile(this);
    }

    @Override
    public void save() {
        save(true);
    }

    @Override
    public void save(boolean sync) {
        store.saveLive(this, sync);
    }

    private void recalcNextId() {
        int max = 0;
        for (String id : factions.keySet()) {
            try {
                int n = Integer.parseInt(id);
                if (n > max) max = n;
            } catch (NumberFormatException ignored) {
                // ignore non-numeric ids
            }
        }
        // nextId is only used for new normal factions (positive ids)
        nextId = Math.max(1, max + 1);
    }

    private void ensureSpecialFactions() {
        // Wilderness
        Faction wilderness = factions.get("0");
        if (wilderness == null) {
            wilderness = store.create("0");
            factions.put("0", wilderness);
            wilderness.setTag(TL.WILDERNESS.toString());
            wilderness.setDescription(TL.WILDERNESS_DESCRIPTION.toString());
        } else {
            if (!wilderness.getTag().equalsIgnoreCase(TL.WILDERNESS.toString())) {
                wilderness.setTag(TL.WILDERNESS.toString());
            }
            if (!wilderness.getDescription().equalsIgnoreCase(TL.WILDERNESS_DESCRIPTION.toString())) {
                wilderness.setDescription(TL.WILDERNESS_DESCRIPTION.toString());
            }
        }

        // SafeZone
        Faction safeZone = factions.get("-1");
        if (safeZone == null) {
            safeZone = store.create("-1");
            factions.put("-1", safeZone);
            safeZone.setTag(TL.SAFEZONE.toString());
            safeZone.setDescription(TL.SAFEZONE_DESCRIPTION.toString());
        } else {
            if (!safeZone.getTag().equalsIgnoreCase(TL.SAFEZONE.toString())) {
                safeZone.setTag(TL.SAFEZONE.toString());
            }
            if (!safeZone.getDescription().equalsIgnoreCase(TL.SAFEZONE_DESCRIPTION.toString())) {
                safeZone.setDescription(TL.SAFEZONE_DESCRIPTION.toString());
            }
        }

        // WarZone
        Faction warZone = factions.get("-2");
        if (warZone == null) {
            warZone = store.create("-2");
            factions.put("-2", warZone);
            warZone.setTag(TL.WARZONE.toString());
            warZone.setDescription(TL.WARZONE_DESCRIPTION.toString());
        } else {
            if (!warZone.getTag().equalsIgnoreCase(TL.WARZONE.toString())) {
                warZone.setTag(TL.WARZONE.toString());
            }
            if (!warZone.getDescription().equalsIgnoreCase(TL.WARZONE_DESCRIPTION.toString())) {
                warZone.setDescription(TL.WARZONE_DESCRIPTION.toString());
            }
        }
    }


    @Override
    public Faction getFactionById(String id) {
        return factions.getOrDefault(id, getNone());
    }

    @Override
    public Faction getByTag(String str) {

        String compStr = normalizeTag(str);
        String indexedId = factionIdsByTag.get(compStr);
        Faction indexedFaction = indexedId == null ? null : factions.get(indexedId);

        if (indexedFaction != null && normalizeTag(indexedFaction.getTag()).equals(compStr)) {
            return indexedFaction;
        }

        if (indexedId != null) factionIdsByTag.remove(compStr, indexedId);

        for (Faction faction : factions.values()) {
            if (normalizeTag(faction.getTag()).equals(compStr)) {
                factionIdsByTag.put(compStr, faction.getId());
                return faction;
            }
        }
        return null;
    }

    @Override
    public Faction getBestTagMatch(String start) {
        String compStr = normalizeTag(start);
        Faction bestMatch = null;
        int bestMatchLength = 0;
        for (Faction faction : factions.values()) {
            String factionCompTag = normalizeTag(faction.getTag());
            if (factionCompTag.startsWith(compStr)) {
                int matchLength = factionCompTag.length();
                if (matchLength > bestMatchLength) {
                    bestMatch = faction;
                    bestMatchLength = matchLength;
                }
            }
        }
        return bestMatch;
    }

    @Override
    public boolean isTagTaken(String str) {
        return this.getByTag(str) != null;
    }

    @Override
    public boolean isValidFactionId(String id) {
        return factions.containsKey(id);
    }

    @Override
    public Faction createFaction() {
        String id = Integer.toString(nextId++);
        Faction faction = store.create(id);
        factions.put(id, faction);
        indexFaction(faction);
        return faction;
    }

    @Override
    public void removeFaction(String id) {
        Faction removed;
        synchronized (this) {
            removed = factions.remove(id);
            if (removed == null) return;
            factionIdsByTag.remove(normalizeTag(removed.getTag()), id);
            ValueData.remove(id);
        }
        if (recruitment != null && removed instanceof MemoryFaction) {
            // Wait for any submission that passed the registry check before removal.
            synchronized (((MemoryFaction) removed).getRecruitment()) {
                recruitment.close(Application.key(removed));
            }
        }
    }

    @Override
    public Set<String> getFactionTags() {
        Set<String> tags = new HashSet<>();
        for (Faction faction : factions.values()) {
            tags.add(faction.getTag());
        }
        return tags;
    }

    @Override
    public ArrayList<Faction> getAllFactions() {
        return new ArrayList<>(factions.values());
    }

    @Override
    public Faction getNone() {
        return factions.get("0");
    }

    @Override
    public Faction getWilderness() {
        return factions.get("0");
    }

    @Override
    public Faction getSafeZone() {
        return factions.get("-1");
    }

    @Override
    public Faction getWarZone() {
        return factions.get("-2");
    }

    private void rebuildTagIndex() {
        factionIdsByTag.clear();
        for (Faction faction : factions.values()) {
            indexFaction(faction);
        }
    }

    private void indexFaction(Faction faction) {

        if (faction == null || faction.getTag() == null) return;

        factionIdsByTag.putIfAbsent(normalizeTag(faction.getTag()), faction.getId());
    }

    private String normalizeTag(String tag) {

        if (tag == null) return "";

        String plainTag = ChatColor.stripColor(tag);
        StringBuilder normalized = new StringBuilder();

        for (char character : plainTag.toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetterOrDigit(character)) normalized.append(character);
        }

        return normalized.toString();
    }

}
