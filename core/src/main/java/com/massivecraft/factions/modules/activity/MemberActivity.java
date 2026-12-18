package com.massivecraft.factions.modules.activity;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.persist.MemoryFaction;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;

/** Connects gameplay events to the faction that accepted them. */
public final class MemberActivity {

    private MemberActivity() {
    }

    public static void start(FPlayer player, ActivitySettings settings) {
        Faction faction = player.getFaction();
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return;
        if (!settings.tracks(ActivityMetric.PLAYTIME) || (player.isAlt() && !settings.isIncludeAlts())) {
            stop(player);
            return;
        }
        stats(faction, player.getId(), settings).start(settings, GameTime.millis());
    }

    public static void stop(FPlayer player) {
        Faction faction = player.getFaction();
        if (!(faction instanceof MemoryFaction)) return;
        MemberStats stats = ((MemoryFaction) faction).getMemberStats().get(player.getId());
        if (stats != null) stats.stop(GameTime.millis());
    }

    public static void bank(Faction faction, FactionBankAction action) {
        if (action.getType() == null || action.getUUID() == null) return;
        FPlayer member = FPlayers.getInstance().getById(action.getUUID());
        if (member == null || member.getFaction() != faction) return;
        ActivityMetric metric;
        switch (action.getType()) {
            case MONEY:
                metric = action.isStatus() ? ActivityMetric.MONEY_IN : ActivityMetric.MONEY_OUT;
                break;
            case TNT:
                metric = action.isStatus() ? ActivityMetric.TNT_IN : ActivityMetric.TNT_OUT;
                break;
            case EXP:
                metric = action.isStatus() ? ActivityMetric.EXP_IN : ActivityMetric.EXP_OUT;
                break;
            default:
                return;
        }
        double amount = action.getPreciseAmount() == null ? action.getAmount() : action.getPreciseAmount();
        GatewayBridge.publish(faction, GatewayEvent.BANK, member.getId(), metric.key() + " " + amount);
        record(faction, member.getId(), member.isAlt(), metric, amount);
    }

    public static void record(FPlayer player, ActivityMetric metric, double amount) {
        if (player == null) return;
        record(player.getFaction(), player.getId(), player.isAlt(), metric, amount);
    }

    public static void record(Faction faction, String memberId, boolean alt, ActivityMetric metric, double amount) {
        record(faction, memberId, alt, metric, amount, GameTime.millis());
    }

    public static void record(Faction faction, String memberId, boolean alt, ActivityMetric metric, double amount, long now) {
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return;
        ActivitySettings settings = AtlasConfig.getInstance().getActivity();
        if (!settings.tracks(metric) || (alt && !settings.isIncludeAlts())) return;
        stats(faction, memberId, settings).record(settings, now, metric, amount);
    }

    public static Map<String, BigDecimal> snapshot(FPlayer player, ActivityPeriod period, long now) {
        return snapshot(player.getFaction(), player.getId(), period, now);
    }

    public static Map<String, BigDecimal> snapshot(Faction faction, String memberId, ActivityPeriod period, long now) {
        if (!(faction instanceof MemoryFaction)) return Collections.emptyMap();
        MemberStats stats = ((MemoryFaction) faction).getMemberStats().get(memberId);
        if (stats == null) return Collections.emptyMap();
        return stats.snapshot(AtlasConfig.getInstance().getActivity(), now, period);
    }

    private static MemberStats stats(Faction faction, String memberId, ActivitySettings settings) {
        return ((MemoryFaction) faction).getMemberStats()
                .computeIfAbsent(memberId, key -> new MemberStats(settings));
    }
}
