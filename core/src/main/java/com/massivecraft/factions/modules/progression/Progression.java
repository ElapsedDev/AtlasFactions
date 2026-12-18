package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.relation.Relation;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class Progression {

    private Progression() {
    }

    public static boolean tracks(ProgressSource source) {
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        return settings.enabled() && settings.getSources().containsKey(source);
    }

    public static void record(Faction faction, FPlayer member, ProgressSource source, int units) {
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        if (!settings.enabled() || !settings.getSources().containsKey(source)) return;
        record(settings, faction, member, Collections.singletonMap(source, units), null);
    }

    public static void enemyKill(FPlayer killer, FPlayer victim) {
        if (killer != null && victim != null) {
            recordAction(killer.getFaction(), killer, ProgressSource.ENEMY_KILLS, victim, 0, false);
        }
    }

    public static void recordAction(Faction faction, FPlayer member, ProgressSource source, FPlayer victim,
                                    int missionUnits, boolean completed) {
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        if (!settings.enabled()) return;
        Map<ProgressSource, Integer> credits = new EnumMap<>(ProgressSource.class);
        if (missionUnits > 0) credits.put(ProgressSource.MISSIONS, missionUnits);
        if (completed) credits.put(ProgressSource.MISSION_COMPLETIONS, 1);
        if (source != null && settings.getSources().containsKey(source)) {
            if (source != ProgressSource.ENEMY_KILLS || isEnemy(faction, victim)) credits.put(source, 1);
        }
        if (!credits.isEmpty()) record(settings, faction, member, credits, victim);
    }

    private static boolean isEnemy(Faction faction, FPlayer victim) {
        if (faction == null || victim == null || victim.isAlt() || !victim.hasFaction()) return false;
        Faction other = victim.getFaction();
        return other != faction && other.isNormal() && faction.getRelationTo(other) == Relation.ENEMY;
    }

    private static void record(ProgressionSettings settings, Faction faction, FPlayer member,
                               Map<ProgressSource, Integer> credits, FPlayer victim) {
        if (member == null || !(faction instanceof MemoryFaction) || !faction.isNormal() || member.isAdminBypassing()
                || (member.isAlt() && !settings.isIncludeAlts()) || FactionsPlugin.getInstance().isLocked()) return;

        FactionProgress.Award award;
        synchronized (faction) {
            if (member.getFaction() != faction || settings != AtlasConfig.getInstance().getFaction().getProgression()) return;
            int capacity = Integer.MAX_VALUE - Math.max(0, faction.getPoints());
            award = ((MemoryFaction) faction).getProgress().contribute(settings, credits, member.getId(),
                    victim == null ? null : victim.getId(), GameTime.millis(), capacity);
            if (award == null) return;
            if (award.getPoints() > 0) faction.addPoints(award.getPoints());
        }

        // Publish only after both the completion marker and native points have been committed.
        int remaining = award.getPoints();
        for (FactionProgress.Objective result : award.getCompleted()) {
            ProgressionSettings.Quest quest = result.getQuest();
            remaining -= result.getRewardPoints();
            if (settings.isGateway()) {
                GatewayBridge.publish(faction, GatewayEvent.QUEST_COMPLETED, member.getName(), quest.getId());
            }
            announce(faction, settings, TL.PROGRESSION_QUEST_COMPLETE, new Refactor("<name>", quest.getName()),
                    new Refactor("<xp>", result.getRewardXp()), new Refactor("<points>", result.getRewardPoints()),
                    new Refactor("<streak>", result.getStreak()));
        }
        for (int number = award.getFirstLevel(); number <= award.getLastLevel(); number++) {
            ProgressionSettings.Level level = settings.getLevels().get(number - 1);
            int credited = Math.min(remaining, level.getPoints());
            remaining -= credited;
            if (settings.isGateway()) {
                GatewayBridge.publish(faction, GatewayEvent.LEVEL_UP, member.getName(), Integer.toString(number));
            }
            announce(faction, settings, TL.PROGRESSION_LEVEL_UP, new Refactor("<level>", number),
                    new Refactor("<name>", level.getName()), new Refactor("<points>", credited));
        }
    }

    private static void announce(Faction faction, ProgressionSettings settings, TL message, Refactor... values) {
        if (!settings.isAnnouncements()) return;
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        for (FPlayer member : faction.getFPlayersWhereOnline(true)) {
            Player player = member.getPlayer();
            if (player == null) continue;
            plugin.getTaskScheduler().runForEntity("progression-" + member.getId(), player, () -> {
                if (player.isOnline() && member.getFaction() == faction && !plugin.isLocked()
                        && settings == AtlasConfig.getInstance().getFaction().getProgression()
                        && (!member.isAlt() || settings.isIncludeAlts())) message.send(player, values);
            });
        }
    }
}
