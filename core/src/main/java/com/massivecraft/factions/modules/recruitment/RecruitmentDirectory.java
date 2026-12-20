package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.persist.MemoryFPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Derived indexes only. The player's bounded history is authoritative, including offline decisions. */
public final class RecruitmentDirectory {

    private final Map<String, MemoryFPlayer> participants = new ConcurrentHashMap<>();
    private final Map<String, Set<MemoryFPlayer>> applicants = new ConcurrentHashMap<>();

    public void clear() {
        participants.clear();
        applicants.clear();
    }

    public void track(MemoryFPlayer player) {
        participants.put(player.getId(), player);
    }

    public void index(MemoryFPlayer player, List<Application> previous) {
        track(player);
        Set<String> current = new HashSet<>();
        for (Application entry : player.getCandidate().history()) {
            String team = entry.getTeam();
            current.add(team);
            applicants.compute(team, (key, players) -> {
                if (players == null) players = ConcurrentHashMap.newKeySet();
                players.add(player);
                return players;
            });
        }
        for (Application entry : previous) {
            if (!current.contains(entry.getTeam())) forget(player, entry.getTeam());
        }
    }

    public void reconcile(Factions factions) {
        for (String key : applicants.keySet()) {
            Faction team = factions.getFactionById(Application.factionId(key));
            if (team == null || !team.isNormal() || !key.equals(Application.key(team))) close(key);
        }
    }

    public void close(String key) {
        Set<MemoryFPlayer> removed = applicants.remove(key);
        if (removed == null) return;
        for (MemoryFPlayer player : removed) player.getCandidate().withdraw(key);
    }

    public void remove(MemoryFPlayer player) {
        participants.remove(player.getId(), player);
        for (Application entry : player.getCandidate().history()) forget(player, entry.getTeam());
    }

    private void forget(MemoryFPlayer player, String team) {
        applicants.computeIfPresent(team, (key, players) -> {
            players.remove(player);
            return players.isEmpty() ? null : players;
        });
    }

    public Collection<MemoryFPlayer> listed(long now) {
        List<MemoryFPlayer> result = new ArrayList<>();
        for (MemoryFPlayer player : participants.values()) {
            if (player.getCandidate().profile().visible(now) && !player.hasFaction()) result.add(player);
        }
        return result;
    }

    public boolean tracked(MemoryFPlayer player) {
        return participants.get(player.getId()) == player;
    }

    public MemoryFPlayer find(String name) {
        return find(name, player -> true);
    }

    public MemoryFPlayer findListed(String name, long now) {
        return resolve(name, player -> !player.hasFaction() && player.getCandidate().profile().visible(now));
    }

    public MemoryFPlayer findApplicant(String name, Faction team, long now) {
        String key = Application.key(team);
        return resolve(name, player -> !player.hasFaction() && player.getCandidate().pending(key, now) != null);
    }

    public MemoryFPlayer findForModeration(String name) {
        MemoryFPlayer byId = participants.get(name);
        return byId != null ? byId : resolve(name, player -> true);
    }

    // Commands prefer the current name owner. Offline names must be unique within the requested view.
    private MemoryFPlayer resolve(String name, Predicate<MemoryFPlayer> available) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            MemoryFPlayer player = participants.get(online.getUniqueId().toString());
            return player != null && available.test(player) ? player : null;
        }
        return find(name, available);
    }

    private MemoryFPlayer find(String name, Predicate<MemoryFPlayer> available) {
        MemoryFPlayer match = null;
        for (MemoryFPlayer player : participants.values()) {
            if (!name.equalsIgnoreCase(player.getRecruitmentName()) || !available.test(player)) continue;
            if (match != null) return null;
            match = player;
        }
        return match;
    }

    public static final class Decision {
        public final String name;
        public final Application entry;

        private Decision(String name, Application entry) {
            this.name = name;
            this.entry = entry;
        }
    }

    public List<Decision> history(Faction faction, long now, int limit) {
        String key = Application.key(faction);
        Comparator<Decision> oldest = Comparator.comparingLong((Decision row) -> row.entry.getSubmitted())
                .thenComparing(row -> row.name);
        PriorityQueue<Decision> recent = new PriorityQueue<>(oldest);
        for (MemoryFPlayer player : applicants.getOrDefault(key, Collections.emptySet())) {
            for (Application entry : player.getCandidate().history()) {
                if (!entry.getTeam().equals(key) || entry.pending(now)) continue;
                recent.add(new Decision(player.getRecruitmentName(), entry));
                if (recent.size() > limit) recent.poll();
            }
        }
        List<Decision> result = new ArrayList<>(recent);
        result.sort(oldest.reversed());
        return result;
    }

    public List<MemoryFPlayer> inbox(Faction faction, long now) {
        String key = Application.key(faction);
        List<MemoryFPlayer> result = new ArrayList<>();
        for (MemoryFPlayer player : applicants.getOrDefault(key, Collections.emptySet())) {
            if (player.getCandidate().pending(key, now) != null && !player.hasFaction()) result.add(player);
        }
        return result;
    }
}
