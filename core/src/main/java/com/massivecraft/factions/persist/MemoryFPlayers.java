package com.massivecraft.factions.persist;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.modules.recruitment.RecruitmentDirectory;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryFPlayers extends FPlayers {

    private final Map<String, FPlayer> fPlayers = new ConcurrentHashMap<>();
    private final FPlayersStore store;
    private final MemoryFactions factions;
    private final RecruitmentDirectory recruitment = new RecruitmentDirectory();

    public RecruitmentDirectory recruitment() {
        return recruitment;
    }

    public MemoryFPlayers(FPlayersStore store) {
        this(store, null);
    }

    public MemoryFPlayers(FPlayersStore store, MemoryFactions factions) {
        this.factions = factions;
        this.store = Objects.requireNonNull(store, "store");
        load();
    }

    @Override
    public void clean() {
        // Retained for API compatibility. Player removal requires an explicit, non-destructive rule.
    }

    @Override
    public Collection<FPlayer> getOnlinePlayers() {
        Collection<FPlayer> onlinePlayers = new ArrayList<>();

        for (FPlayer fPlayer : fPlayers.values()) {
            if (fPlayer == null) continue;

            Player player = fPlayer.getPlayer();
            if (player != null && player.isOnline()) onlinePlayers.add(fPlayer);
        }

        return onlinePlayers;
    }

    @Override
    public FPlayer getByPlayer(Player player) {
        if (player == null) return null;
        return getById(player.getUniqueId().toString());
    }

    @Override
    public Collection<FPlayer> getAllFPlayers() {
        return Collections.unmodifiableList(new ArrayList<>(fPlayers.values()));
    }

    @Override
    public void save() {
        save(true);
    }

    @Override
    public void save(boolean sync) {
        store.save(new HashMap<>(fPlayers), sync);
    }

    @Override
    public FPlayer getByOfflinePlayer(OfflinePlayer player) {
        if (player == null || player.getUniqueId() == null) return null;
        return getById(player.getUniqueId().toString());
    }

    @Override
    public FPlayer getById(String id) {
        if (id == null) return null;
        return fPlayers.computeIfAbsent(id, key -> Objects.requireNonNull(
                store.create(key),
                "The player store returned null for " + key
        ));
    }

    @Override
    public void load() {
        Map<String, FPlayer> loaded = store.load();
        fPlayers.clear();
        recruitment.clear();
        if (loaded != null) fPlayers.putAll(loaded);
        for (FPlayer player : fPlayers.values()) {
            if (player instanceof MemoryFPlayer && !((MemoryFPlayer) player).getCandidate().empty()) {
                recruitment.index((MemoryFPlayer) player, Collections.emptyList());
            }
        }
        if (factions != null) factions.attachRecruitment(recruitment);
    }

    @Override
    public void remove(String id) {
        if (id == null) return;
        FPlayer removed = fPlayers.remove(id);
        if (removed instanceof MemoryFPlayer) recruitment.remove((MemoryFPlayer) removed);
    }
}
