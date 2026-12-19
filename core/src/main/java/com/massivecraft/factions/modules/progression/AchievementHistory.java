package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.config.settings.RewardSettings.Achievement;
import lombok.Value;

import java.util.HashMap;
import java.util.Map;

/** Saved separately from the editable display text and console commands. */
public final class AchievementHistory {

    private String source;
    private boolean permanent;
    private int target;
    private int progress;
    private int rewardXp;
    private int rewardPoints;
    private long completedAt;
    private Map<String, Integer> contributions = new HashMap<>();

    @Value
    public static class Entry {
        Achievement achievement;
        int target;
        int progress;
        int personal;
        int rewardXp;
        int rewardPoints;
        boolean permanent;
        long completedAt;

        public boolean isComplete() {
            return completedAt > 0;
        }
    }

    AchievementHistory(Achievement rule) {
        source = rule.getSource();
        permanent = rule.isPermanent();
        target = rule.getTarget();
        rewardXp = rule.getXp();
        rewardPoints = rule.getPoints();
    }

    private AchievementHistory() {
    }

    boolean visibleIn(boolean current) {
        return permanent || current;
    }

    boolean complete() {
        return completedAt > 0;
    }

    boolean matches(Achievement rule) {
        return source.equals(rule.getSource());
    }

    boolean canAdvance(Achievement rule, String member, int units) {
        if (complete() || !matches(rule)) return false;
        if ("contributors".equals(source)) return !contributions.containsKey(member);
        if (isRecord()) return units > progress;
        return units > 0;
    }

    private boolean isRecord() {
        return "level".equals(source) || "top-minutes".equals(source) || "quest-streak".equals(source);
    }

    Entry entry(Achievement rule, String member, boolean levels) {
        return new Entry(rule, target, progress, contributions.getOrDefault(member, 0),
                levels || complete() ? rewardXp : 0, rewardPoints, permanent, completedAt);
    }

    boolean advance(Achievement rule, String member, int units, boolean levels, int capacity, long now) {
        if (!canAdvance(rule, member, units)) return false;
        if ("contributors".equals(source)) {
            units = 1;
        } else if (isRecord()) {
            // A high-water mark, never a sum of successive readings.
            units -= progress;
            member = null;
        }
        int credit = Math.min(target - progress, units);
        if (credit <= 0) return false;
        if (member != null) contributions.merge(member, credit, Integer::sum);
        progress += credit;
        if (progress < target) return false;
        completedAt = now;
        rewardPoints = Math.min(capacity, rewardPoints);
        if (!levels) rewardXp = 0;
        return true;
    }

    AchievementHistory copy() {
        AchievementHistory copy = new AchievementHistory();
        copy.source = source;
        copy.permanent = permanent;
        copy.target = target;
        copy.progress = progress;
        copy.rewardXp = rewardXp;
        copy.rewardPoints = rewardPoints;
        copy.completedAt = completedAt;
        copy.contributions.putAll(contributions);
        return copy;
    }

    boolean valid() {
        if (source == null || target <= 0 || target > 10000000 || progress <= 0 || progress > target
                || rewardXp < 0 || rewardXp > 10000000 || rewardPoints < 0 || rewardPoints > 1000000
                || completedAt < 0 || complete() != (progress == target) || contributions == null) return false;
        if (isRecord()) return contributions.isEmpty();
        if (!"contributors".equals(source) && !"quests".equals(source)) {
            boolean recognized = false;
            for (ProgressSource value : ProgressSource.values()) recognized |= source.equals(value.key());
            if (!recognized) return false;
        }
        long total = 0;
        for (Map.Entry<String, Integer> entry : contributions.entrySet()) {
            Integer units = entry.getValue();
            if (!FactionProgress.validPlayer(entry.getKey()) || units == null || units <= 0
                    || ("contributors".equals(source) && units != 1)) return false;
            total += units;
        }
        return total == progress;
    }
}
