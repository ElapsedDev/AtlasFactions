package com.massivecraft.factions.gateway;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Role;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class GatewaySnapshot {

    private GatewaySnapshot() {
    }

    // The numeric ID alone can be reused on restart. Leadership changes also invalidate issued keys.
    static String reference(Faction faction) {
        if (faction == null || !faction.isNormal()) return null;
        FPlayer leader = faction.getFPlayerLeader();
        if (leader == null || leader.isAlt() || leader.getRole() != Role.LEADER || leader.getFaction() != faction) {
            return null;
        }
        return reference(faction, leader.getId());
    }

    static String reference(Faction faction, String leaderId) {
        return faction.getId() + ":" + faction.getFoundedDate() + ":" + leaderId;
    }

    static Faction resolve(String reference) {
        int separator = reference.indexOf(':');
        if (separator < 1) return null;
        Faction faction = Factions.getInstance().getFactionById(reference.substring(0, separator));
        return reference.equals(reference(faction)) ? faction : null;
    }

    static Map<String, Object> capture(String ref, boolean locked) {
        Faction faction = resolve(ref);
        if (!(faction instanceof MemoryFaction)) return null;
        AtlasConfig config = AtlasConfig.getInstance();
        long now = GameTime.millis();
        Map<String, Object> data = new HashMap<>();
        data.put("time", now);
        data.put("tag", faction.getTag());
        data.put("open", faction.getOpen());
        data.put("description", faction.getDescription());
        data.put("points", faction.getPoints());
        data.put("members", faction.getSize());
        data.put("shield", faction.isShieldActive());
        data.put("raiding", faction.isRaidTimerActive());
        CheckSettings settings = config.getChecks();
        if (settings.isEnabled()) {
            DefenseChecks checks = ((MemoryFaction) faction).getDefenseChecks();
            for (CheckType type : CheckType.values()) {
                if (!type.rules(settings).isEnabled()) continue;
                boolean paused = locked || type.paused(faction, settings, config.getFaction().isGrace());
                DefenseChecks.Status status = checks.preview(type, type.rules(settings), paused, now);
                Map<String, Object> check = new HashMap<>();
                check.put("paused", paused);
                check.put("remainingMs", status.getRemaining());
                if (status.getLast() != null) check.put("lastCheck", status.getLast().getTime());
                data.put(type.getCommand(), check);
            }
        }
        ProgressionSettings rules = config.getFaction().getProgression();
        FactionProgress progress = ((MemoryFaction) faction).getProgress();
        if (rules.isGateway() && rules.enabled()) {
            data.put("progression", progression(rules, progress.view(rules, null, now)));
        }
        if (config.getPlugin().isGatewayActivity() && config.getActivity().isEnabled()) {
            Map<String, Object> members = new HashMap<>();
            for (FPlayer member : faction.getFPlayers()) {
                if (member.isAlt() || member.getFaction() != faction) continue;
                String id = member.getId();
                Map<String, BigDecimal> stats = MemberActivity.snapshot(faction, id, ActivityPeriod.SEASON, now);
                if (rules.isGateway() && rules.isLevelsEnabled()) {
                    stats = new HashMap<>(stats);
                    stats.put("progression-xp", BigDecimal.valueOf(progress.memberXp(rules, id)));
                }
                members.put(id, stats);
            }
            data.put("contributions", members);
        }
        return data;
    }

    private static Map<String, Object> progression(ProgressionSettings rules, FactionProgress.View view) {
        Map<String, Object> result = new HashMap<>();
        result.put("season", rules.getSeason());
        if (rules.isLevelsEnabled()) {
            result.put("level", view.getLevel());
            result.put("xp", view.getXp());
            result.put("nextLevelXp", view.getNextLevelXp());
        }
        if (rules.isQuestsEnabled()) {
            List<Map<String, Object>> quests = new ArrayList<>();
            for (FactionProgress.Objective objective : view.getObjectives()) {
                ProgressionSettings.Quest quest = objective.getQuest();
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", quest.getId());
                entry.put("name", quest.getName());
                entry.put("source", quest.getSource().key());
                entry.put("period", quest.isWeekly() ? "weekly" : "daily");
                entry.put("minimumLevel", quest.getMinimumLevel());
                entry.put("target", objective.getTarget());
                entry.put("progress", objective.getProgress());
                entry.put("locked", objective.isLocked());
                entry.put("complete", objective.isComplete());
                entry.put("streak", objective.getStreak());
                entry.put("resetsAt", objective.getResetsAt());
                entry.put("rewardXp", objective.getRewardXp());
                entry.put("points", objective.getRewardPoints());
                quests.add(entry);
            }
            result.put("quests", quests);
        }
        if (rules.getRewards().isAchievementsEnabled()) {
            List<Map<String, Object>> achievements = new ArrayList<>();
            for (AchievementHistory.Entry milestone : view.getAchievements()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", milestone.getAchievement().getId());
                entry.put("name", milestone.getAchievement().getName());
                entry.put("tier", milestone.getAchievement().getTier());
                entry.put("source", milestone.getAchievement().getSource());
                entry.put("target", milestone.getTarget());
                entry.put("progress", milestone.getProgress());
                entry.put("permanent", milestone.isPermanent());
                entry.put("complete", milestone.isComplete());
                entry.put("completedAt", milestone.getCompletedAt());
                entry.put("rewardXp", milestone.getRewardXp());
                entry.put("points", milestone.getRewardPoints());
                entry.put("badge", milestone.getAchievement().getBadge());
                entry.put("title", milestone.getAchievement().getTitle());
                achievements.add(entry);
            }
            result.put("achievements", achievements);
        }
        if (view.getPerks() != null) {
            result.put("perkSlots", view.getPerks().getSlots());
            result.put("nextPerkChange", view.getPerks().getNextChange());
            List<Map<String, Object>> perks = new ArrayList<>();
            for (PerkSelection.Choice choice : view.getPerks().getChoices()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", choice.getPerk().getId());
                entry.put("name", choice.getPerk().getName());
                entry.put("category", choice.getPerk().getCategory());
                entry.put("minimumLevel", choice.getPerk().getMinimumLevel());
                entry.put("effect", choice.getPerk().getEffect().key());
                entry.put("bonus", choice.getPerk().getBonus());
                entry.put("unlocked", choice.isUnlocked());
                entry.put("active", choice.isActive());
                perks.add(entry);
            }
            result.put("perks", perks);
        }
        return result;
    }
}
