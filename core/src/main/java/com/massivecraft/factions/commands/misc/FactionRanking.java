package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.util.Times;
import lombok.Value;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FactionRanking implements Runnable {

    public static Faction verifiedLeader() {
        List<Entry> ranked = entries(false);
        if (ranked.isEmpty() || ranked.get(0).getScore() <= 0
                || (ranked.size() > 1 && ranked.get(0).getScore() == ranked.get(1).getScore())) return null;
        for (Entry entry : ranked) if (!entry.getValue().isVerified()) return null;
        return Factions.getInstance().getFactionById(ranked.get(0).getId());
    }

    private final NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
    private List<String> previousOrder = Collections.emptyList();
    private Map<String, Integer> previousVerified = Collections.emptyMap();

    @Override
    public void run() {
        FactionTopSettings settings = AtlasConfig.getInstance().getFactionTop();
        if (!settings.isEnabled()) {
            previousOrder = Collections.emptyList();
            previousVerified = Collections.emptyMap();
            return;
        }
        List<Entry> ranked = entries(false);
        Map<Integer, String> positions = new HashMap<>();
        List<String> order = new ArrayList<>(ranked.size());
        Map<String, Integer> verified = new HashMap<>();
        for (Entry entry : ranked) {
            String id = entry.getId();
            order.add(id);
            int position = order.size();
            if (entry.getValue().isVerified()) verified.put(id, position);
            entry.getValue().setPosition(position);
            positions.put(position, Factions.getInstance().getFactionById(id).getTag());
        }
        ValueData.replacePositions(positions);
        publishRanking(ranked, verified);
        if (settings.isBroadcastChanges()) announceChanges(settings, ranked, verified);
        previousOrder = order;
        previousVerified = verified;
    }

    private void publishRanking(List<Entry> ranked, Map<String, Integer> verified) {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        if (plugin == null || !plugin.getGateway().enabled()) return;
        int limit = Math.min(100, AtlasConfig.getInstance().getPlugin().getGatewayTop());
        List<Map<String, Object>> entries = new ArrayList<>();
        for (Entry entry : ranked) {
            Faction faction = Factions.getInstance().getFactionById(entry.getId());
            Integer previous = previousVerified.get(entry.getId());
            Integer current = verified.get(entry.getId());
            if (previous != null && current != null && !previous.equals(current)) {
                GatewayBridge.publish(faction, GatewayEvent.TOP_CHANGED, "", previous + " -> " + current);
            }
            if (entries.size() >= limit) continue;
            Map<String, Object> row = new HashMap<>();
            row.put("tag", faction.getTag());
            row.put("score", entry.getScore());
            row.put("verified", current != null);
            entries.add(row);
        }
        plugin.getGateway().ranking(entries);
    }

    private void announceChanges(FactionTopSettings settings, List<Entry> ranked, Map<String, Integer> verified) {
        int places = Math.min(settings.getBroadcastPlaces(), Math.min(ranked.size(), previousOrder.size()));
        for (int index = 0; index < places; index++) {
            Entry next = ranked.get(index);
            String oldId = previousOrder.get(index);
            Integer from = previousVerified.get(next.getId());
            Integer to = verified.get(oldId);
            // A rename, a new entry or a disappearing faction is not an overtake.
            if (from == null || to == null || from <= index + 1 || to <= index + 1
                    || !previousVerified.containsKey(oldId) || !verified.containsKey(next.getId())) continue;

            long difference = next.getScore() - ranked.get(to - 1).getScore();
            if (difference <= 0) continue;
            Factions factions = Factions.getInstance();
            TL.broadcast(settings.getBroadcastEntry(),
                    new Refactor("<position>", index + 1),
                    new Refactor("<new-faction>", factions.getFactionById(next.getId()).getTag()),
                    new Refactor("<old-faction>", factions.getFactionById(oldId).getTag()),
                    new Refactor("<value>", format.format(difference)));
        }
    }

    static List<Entry> entries(boolean potential) {
        if (!AtlasConfig.getInstance().getFactionTop().isEnabled()) return Collections.emptyList();
        Map<String, FactionValue> values = ValueData.snapshot();
        values.entrySet().removeIf(entry -> {
            Faction faction = Factions.getInstance().getFactionById(entry.getKey());
            return faction == null || faction.isSystemFaction() || !entry.getKey().equals(entry.getValue().getId())
                    || entry.getValue().getLastCheckTimeStamp() <= 0;
        });
        return rank(values, potential);
    }

    static LinkedList<FactionValue> sort(Map<String, FactionValue> values, boolean potential) {
        LinkedList<FactionValue> result = new LinkedList<>();
        for (Entry entry : rank(values, potential)) result.add(entry.getValue());
        return result;
    }

    private static List<Entry> rank(Map<String, FactionValue> values, boolean potential) {
        List<Entry> ranked = new ArrayList<>(values.size());
        values.forEach((id, value) -> ranked.add(new Entry(id, value, score(value, potential))));
        ranked.sort(Comparator.comparingLong(Entry::getScore).reversed().thenComparing(Entry::getId));
        return ranked;
    }

    static long score(FactionValue value, boolean potential) {
        if (potential) return value.calculatePotential();
        return value.isScanIncomplete() ? value.getLastCheckValue() : value.calculate();
    }

    static String status(FactionValue value) {
        if (value.isVerified()) return "";
        long age = Math.max(0L, GameTime.millis() - value.getLastCheckTimeStamp());
        return " &c[Last scan " + Times.getDurationBreakdown(age) + " ago]";
    }

    @Value
    static class Entry {
        String id;
        FactionValue value;
        long score;
    }
}
