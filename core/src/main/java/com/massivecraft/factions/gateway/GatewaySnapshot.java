package com.massivecraft.factions.gateway;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.competition.TopHistory;
import com.massivecraft.factions.modules.duties.DutyReport;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.persist.MemoryFPlayer;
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

    static String playerReference(Faction faction, String id) {
        return reference(faction, "player-" + id);
    }

    static Faction resolve(String reference) {
        int separator = reference.indexOf(':');
        if (separator < 1) return null;
        Faction faction = Factions.getInstance().getFactionById(reference.substring(0, separator));
        return reference.equals(reference(faction)) ? faction : null;
    }

    static Map<String, Object> capture(String ref, boolean locked) {
        if (GatewayAuth.playerReference(ref)) return capturePlayer(ref);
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
        MemoryFaction owner = (MemoryFaction) faction;
        RecruitmentSettings recruitment = config.getRecruitment();
        if (recruitment.factionsEnabled() && recruitment.isGateway()) recruitment(data, owner, recruitment, now);
        if (config.getDuties().isEnabled() && config.getDuties().isGateway()) {
            DutyReport report = new DutyReport(owner.getDuties().entries(), now, config.getActivity().getZone(),
                    config.getDuties().eventsEnabled());
            DutyReport.Totals totals = report.getTotal();
            Map<String, Object> tasks = new HashMap<>();
            tasks.put("open", totals.getOpen());
            tasks.put("scheduled", totals.getScheduled());
            tasks.put("review", totals.getReview());
            data.put("tasks", tasks);
            if (config.getDuties().reportsEnabled()) {
                Map<String, Object> attendance = new HashMap<>();
                attendance.put("weekStart", report.getWeekStart());
                attendance.put("done", totals.getDone());
                attendance.put("missed", totals.getMissed());
                attendance.put("completionRate", totals.rate());
                attendance.put("attended", totals.getAttended());
                attendance.put("absent", totals.getAbsent());
                data.put("attendance", attendance);
            }
        }
        RaidSettings raids = config.getRaid();
        if (raids.isReportsEnabled() && raids.isReportsGateway()) {
            RaidReports.Snapshot snapshot = owner.raidSnapshot(Math.min(raids.getReportLimit(), 20));
            data.put("raiding", snapshot.isTimerActive());
            data.put("raids", reports(snapshot.getActive()));
            data.put("raidHistory", reports(snapshot.getHistory()));
        } else {
            data.put("raiding", faction.isRaidTimerActive());
        }
        FactionTopSettings top = config.getFactionTop();
        if (top.isEnabled() && top.isHistoryEnabled() && top.isHistoryGateway()) {
            data.put("topHistory", standings(owner.getTopHistory(), top));
        }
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

    private static Map<String, Object> capturePlayer(String ref) {
        FPlayer player = member(ref);
        return player == null ? null : playerView((MemoryFaction) player.getFaction(), player);
    }

    static FPlayer member(String ref) {
        int separator = ref.indexOf(':');
        if (separator < 1) return null;
        Faction faction = Factions.getInstance().getFactionById(ref.substring(0, separator));
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return null;
        for (FPlayer player : faction.getFPlayers()) {
            if (player.isAlt() || player.getFaction() != faction || !playerReference(faction, player.getId()).equals(ref)) {
                continue;
            }
            return player;
        }
        return null;
    }

    private static Map<String, Object> playerView(MemoryFaction faction, FPlayer player) {
        AtlasConfig config = AtlasConfig.getInstance();
        ProgressionSettings rules = config.getFaction().getProgression();
        Role role = player.getRole();
        long now = GameTime.millis();
        Map<String, Object> data = new HashMap<>();
        data.put("time", now);
        data.put("playerId", player.getId());
        data.put("name", player.getName());
        data.put("tag", faction.getTag());
        data.put("members", faction.getSize());
        data.put("points", faction.getPoints());
        Map<String, Number> totals = new HashMap<>();
        if (rules.isGateway() && rules.enabled()) {
            FactionProgress.View view = faction.getProgress().view(rules, player.getId(), now);
            Map<String, Object> progress = progression(rules, view);
            if (!role.isAtLeast(rules.getLevelRole())) {
                progress.remove("level");
                progress.remove("xp");
                progress.remove("nextLevelXp");
            } else if (rules.isLevelsEnabled() && config.getPlugin().isGatewayActivity()) {
                totals.put("progression-xp", view.getPersonalXp());
            }
            if (!role.isAtLeast(rules.getQuestRole())) progress.remove("quests");
            if (!role.isAtLeast(rules.getRewards().getAchievementRole())) progress.remove("achievements");
            if (!role.isAtLeast(rules.getRewards().getPerkRole())) {
                progress.remove("perks");
                progress.remove("perkSlots");
                progress.remove("nextPerkChange");
            }
            data.put("progression", progress);
        }
        if (config.getPlugin().isGatewayActivity() && config.getActivity().isEnabled()) {
            Map<String, BigDecimal> stats = MemberActivity.snapshot(player, ActivityPeriod.SEASON, now);
            for (ActivityMetric metric : new ActivityMetric[]{ActivityMetric.WALL_CHECKS,
                    ActivityMetric.BUFFER_CHECKS, ActivityMetric.MISSIONS}) {
                if (config.getActivity().tracks(metric)) {
                    totals.put(metric.key(), stats.getOrDefault(metric.key(), BigDecimal.ZERO));
                }
            }
        }
        if (!totals.isEmpty()) data.put("totals", totals);
        return data;
    }

    // Only the faction's published choices and aggregate counts may leave the server.
    private static void recruitment(Map<String, Object> data, MemoryFaction owner, RecruitmentSettings rules, long now) {
        Listing listing = owner.getRecruitment().copy();
        Map<String, Object> result = new HashMap<>();
        result.put("listed", listing.visible(now));
        if (listing.visible(now)) {
            result.put("roles", listing.getRoles());
            result.put("region", listing.getRegion());
            result.put("schedule", listing.getSchedule());
            result.put("experience", listing.getExperience());
            result.put("zone", listing.getZone());
            result.put("expires", listing.getExpires());
        }
        data.put("recruitment", result);
        if (!rules.applicationsEnabled()) return;
        int pending = 0;
        int shortlisted = 0;
        String key = Application.key(owner);
        for (MemoryFPlayer candidate : Recruitment.directory().inbox(owner, now)) {
            Application entry = candidate.getCandidate().pending(key, now);
            if (entry == null) continue;
            if (entry.getStatus() == Application.Status.SHORTLISTED) shortlisted++;
            else pending++;
        }
        Map<String, Integer> counts = new HashMap<>();
        counts.put("pending", pending);
        counts.put("shortlisted", shortlisted);
        data.put("applications", counts);
    }

    // Keep identities and locations out of report snapshots, even with member statistics enabled.
    static List<Map<String, Object>> reports(List<RaidReports.Report> reports) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RaidReports.Report report : reports) {
            Map<String, Object> row = new HashMap<>();
            row.put("attacker", report.getAttacker());
            row.put("defender", report.getDefender());
            row.put("started", report.getStarted());
            row.put("lastHit", report.getLastHit());
            row.put("lastKill", report.getLastKill());
            row.put("breach", report.getBreach());
            row.put("ended", report.getEnded());
            row.put("result", report.getResult());
            row.put("hits", report.getHits());
            row.put("attackerKills", report.getAttackerKills());
            row.put("defenderKills", report.getDefenderKills());
            row.put("participants", report.getParticipants().size());
            row.put("truncated", report.isTruncated());
            if (report.getOpening() >= 0) row.put("opening", report.getOpening());
            if (report.getClosing() >= 0) row.put("closing", report.getClosing());
            rows.add(row);
        }
        return rows;
    }

    private static Map<String, Object> standings(TopHistory history, FactionTopSettings rules) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        TopHistory snapshot = history.copy();
        TopHistory.Summary summary = snapshot.summary(rules.getMaxGapSeconds());
        if (summary != null) {
            result.put("peak", summary.getPeak());
            result.put("leadMillis", summary.getLeadMillis());
            if (summary.getHour() != null) result.put("hour", summary.getHour());
            if (summary.getDay() != null) result.put("day", summary.getDay());
            if (summary.getMovement() != null) result.put("movement", summary.getMovement());
        }
        for (TopHistory.Sample sample : snapshot.recent(Math.min(96, rules.getHistoryLimit()))) {
            Map<String, Object> row = new HashMap<>();
            row.put("time", sample.getTime());
            row.put("rank", sample.getRank());
            row.put("score", sample.getScore());
            rows.add(row);
        }
        result.put("samples", rows);
        if (rules.getPayoutAt() > 0) result.put("payoutAt", rules.getPayoutAt());
        return result;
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
