package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.relation.Relation;
import org.bukkit.Bukkit;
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
        Runnable notification = credit(faction, member, source, units);
        if (notification != null) notification.run();
    }

    // Compound updates can commit under the faction lock and publish after releasing it.
    public static Runnable credit(Faction faction, FPlayer member, ProgressSource source, int units) {
        return credit(faction, member, source, units, 0L);
    }

    public static Runnable credit(Faction faction, FPlayer member, ProgressSource source, int units, long acceptedAt) {
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        if (!settings.enabled() || !settings.getSources().containsKey(source)) return null;
        return credit(settings, faction, member, Collections.singletonMap(source, units), null, acceptedAt);
    }

    public static void enemyKill(FPlayer killer, FPlayer victim) {
        if (killer != null && victim != null) {
            recordAction(killer.getFaction(), killer, ProgressSource.ENEMY_KILLS, victim, 0, false);
        }
    }

    public static void recordAction(Faction faction, FPlayer member, ProgressSource source, FPlayer victim,
                                    int missionUnits, boolean completed) {
        if (!AtlasConfig.getInstance().getFaction().getProgression().enabled()) return;
        Map<ProgressSource, Integer> credits = missionCredits(missionUnits, completed);
        Runnable notification = creditAction(faction, member, source, victim, credits, 0L);
        if (notification != null) notification.run();
    }

    public static Map<ProgressSource, Integer> missionCredits(int units, boolean completed) {
        Map<ProgressSource, Integer> credits = new EnumMap<>(ProgressSource.class);
        if (units > 0) credits.put(ProgressSource.MISSIONS, units);
        if (completed) credits.put(ProgressSource.MISSION_COMPLETIONS, 1);
        return credits;
    }

    // Include the direct source in the same award as its mission and duty. Eligibility uses the pre-action level.
    public static Runnable creditAction(Faction faction, FPlayer member, ProgressSource source, FPlayer victim,
                                        Map<ProgressSource, Integer> credits, long acceptedAt) {
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        if (!settings.enabled()) return null;
        if (source != null && settings.getSources().containsKey(source)
                && (source != ProgressSource.ENEMY_KILLS || isEnemy(faction, victim))) {
            credits.put(source, 1);
        }
        return credits.isEmpty() ? null : credit(settings, faction, member, credits, victim, acceptedAt);
    }

    private static boolean isEnemy(Faction faction, FPlayer victim) {
        if (faction == null || victim == null || victim.isAlt() || !victim.hasFaction()) return false;
        Faction other = victim.getFaction();
        return other != faction && other.isNormal() && faction.getRelationTo(other) == Relation.ENEMY;
    }

    private static Runnable credit(ProgressionSettings settings, Faction faction, FPlayer member,
                                   Map<ProgressSource, Integer> credits, FPlayer victim, long acceptedAt) {
        if (member == null || !(faction instanceof MemoryFaction) || !faction.isNormal() || member.isAdminBypassing()
                || (member.isAlt() && !settings.isIncludeAlts()) || FactionsPlugin.getInstance().isLocked()) return null;

        FactionProgress.Award award;
        synchronized (faction) {
            if (member.getFaction() != faction || settings != AtlasConfig.getInstance().getFaction().getProgression()) return null;
            int capacity = Integer.MAX_VALUE - Math.max(0, faction.getPoints());
            award = ((MemoryFaction) faction).getProgress().contribute(settings, credits, member.getId(),
                    victim == null ? null : victim.getId(), acceptedAt > 0 ? acceptedAt : GameTime.millis(), capacity);
            if (award == null) return null;
            if (award.getPoints() > 0) faction.addPoints(award.getPoints());
        }

        return () -> publish(faction, member.getName(), settings, award);
    }

    public static int bonus(Faction faction, Effect effect) {
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return 0;
        ProgressionSettings settings = AtlasConfig.getInstance().getFaction().getProgression();
        if (settings == null || !settings.getRewards().isPerksEnabled()) return 0;
        return ((MemoryFaction) faction).getProgress().bonus(settings, effect);
    }

    public static void top(Faction faction, ProgressionSettings settings, int minutes, long now) {
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return;
        FactionProgress.Award award;
        synchronized (faction) {
            if (settings != AtlasConfig.getInstance().getFaction().getProgression()
                    || FactionsPlugin.getInstance().isLocked()) return;
            int capacity = Integer.MAX_VALUE - Math.max(0, faction.getPoints());
            award = ((MemoryFaction) faction).getProgress().top(settings, minutes, now, capacity);
            if (award == null) return;
            if (award.getPoints() > 0) faction.addPoints(award.getPoints());
        }
        publish(faction, "", settings, award);
    }

    private static void publish(Faction faction, String player, ProgressionSettings settings, FactionProgress.Award award) {
        // Publish only after both the completion marker and native points have been committed.
        int remaining = award.getPoints();
        for (FactionProgress.Objective result : award.getCompleted()) {
            ProgressionSettings.Quest quest = result.getQuest();
            remaining -= result.getRewardPoints();
            if (settings.isGateway()) {
                GatewayBridge.publish(faction, GatewayEvent.QUEST_COMPLETED, player, quest.getId());
            }
            announce(faction, settings, TL.PROGRESSION_QUEST_COMPLETE, new Refactor("<name>", quest.getName()),
                    new Refactor("<xp>", result.getRewardXp()), new Refactor("<points>", result.getRewardPoints()),
                    new Refactor("<streak>", result.getStreak()));
        }
        for (AchievementHistory.Entry result : award.getUnlocked()) {
            remaining -= result.getRewardPoints();
            String id = result.getAchievement().getId();
            if (settings.isGateway()) GatewayBridge.publish(faction, GatewayEvent.ACHIEVEMENT_UNLOCKED, player, id);
            announce(faction, settings, TL.PROGRESSION_ACHIEVEMENT, new Refactor("<name>", result.getAchievement().getName()),
                    new Refactor("<tier>", result.getAchievement().getTier()), new Refactor("<xp>", result.getRewardXp()),
                    new Refactor("<points>", result.getRewardPoints()));
            if (!result.getAchievement().getCommands().isEmpty()) {
                FactionsPlugin.getInstance().getTaskScheduler().runGlobal("achievement-" + faction.getId() + "-" + id,
                        () -> dispatch(faction, settings, result, player));
            }
        }
        for (int number = award.getFirstLevel(); number <= award.getLastLevel(); number++) {
            ProgressionSettings.Level level = settings.getLevels().get(number - 1);
            int credited = Math.min(remaining, level.getPoints());
            remaining -= credited;
            if (settings.isGateway()) {
                GatewayBridge.publish(faction, GatewayEvent.LEVEL_UP, player, Integer.toString(number));
            }
            announce(faction, settings, TL.PROGRESSION_LEVEL_UP, new Refactor("<level>", number),
                    new Refactor("<name>", level.getName()), new Refactor("<points>", credited));
        }
    }

    private static void dispatch(Faction faction, ProgressionSettings settings, AchievementHistory.Entry entry,
                                 String player) {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        for (String template : entry.getAchievement().getCommands()) {
            if (settings != AtlasConfig.getInstance().getFaction().getProgression() || plugin.isLocked()
                    || !faction.getId().matches("[0-9]+")
                    || (template.contains("<player>") && !player.matches("[a-zA-Z0-9_]{1,16}"))) {
                plugin.getLogger().warning("Skipped achievement command for " + entry.getAchievement().getId());
                return;
            }
            String command = template.replace("<faction-id>", faction.getId()).replace("<player>", player);
            try {
                if (Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command)) continue;
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("Achievement command failed with " + failure.getClass().getSimpleName());
            }
            // External commands may have partially succeeded. Never replay the batch automatically.
            plugin.getLogger().warning("Review achievement " + entry.getAchievement().getId() + " for faction " + faction.getId());
            return;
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
