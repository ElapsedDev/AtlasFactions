package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings.Quest;
import com.massivecraft.factions.config.settings.ProgressionSettings.Source;
import lombok.Value;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Season totals, per-member limits and one current window per quest. Reads never roll the calendar. */
public final class FactionProgress {

    private String season;
    private long xp;
    private int rewardedLevel;
    private final Map<String, Member> members = new HashMap<>();
    private final Map<String, Long> victims = new HashMap<>();
    private final Map<String, Window> windows = new HashMap<>();

    @Value
    public static class Objective {
        Quest quest;
        int target;
        int progress;
        int personal;
        int streak;
        boolean complete;
        boolean locked;
        long resetsAt;
        int rewardXp;
        int rewardPoints;
    }

    @Value
    public static class View {
        long xp;
        long personalXp;
        int level;
        int nextLevelXp;
        List<Objective> objectives;
    }

    @Value
    public static class Award {
        int points;
        int firstLevel;
        int lastLevel;
        List<Objective> completed;
    }

    private static final class Member {
        private long xp;
        private final Map<String, Counter> sources = new HashMap<>();
    }

    private static final class Counter {
        private long day;
        private long last;
        private int units;

        private int accept(Source rule, int amount, long today, long now) {
            if (today < day || (last > 0 && now - last < rule.getCooldown())) return 0;
            if (today > day) {
                units = 0;
                day = today;
            }
            int accepted = Math.min(rule.getDailyLimit() - units, amount);
            if (accepted <= 0) return 0;
            units += accepted;
            last = now;
            return accepted;
        }
    }

    private static final class Window {
        private long start;
        private int progress;
        private boolean complete;
        private int streak;
        private int target;
        private int rewardXp;
        private int rewardPoints;
        private final Map<String, Integer> contributions = new HashMap<>();

        private int streakAt(long period, int days) {
            if (start == period) return streak;
            return complete && start + days == period ? streak : 0;
        }

        private boolean advance(ProgressionSettings rules, Quest quest, String member, int units, long period) {
            if (period < start) return false;
            if (period > start) {
                streak = streakAt(period, days(quest));
                start = period;
                complete = false;
                progress = 0;
                target = 0;
                contributions.clear();
            }
            if (complete) return false;
            if (target == 0) {
                // A window started before targets were saved still needs a real contribution to finish.
                target = Math.max(quest.getTarget(), progress + 1);
                rewardXp = questXp(rules, quest, streak);
                rewardPoints = quest.getPoints();
            }
            int accepted = Math.min(units, target - progress);
            if (accepted <= 0) return false;
            contributions.merge(member, accepted, Integer::sum);
            progress += accepted;
            if (progress < target) return false;
            complete = true;
            streak++;
            return true;
        }
    }

    public Award contribute(ProgressionSettings rules, ProgressSource source, String memberId,
                            int amount, String victim, long now) {
        return contribute(rules, Collections.singletonMap(source, amount), memberId, victim, now, Integer.MAX_VALUE);
    }

    synchronized Award contribute(ProgressionSettings rules, Map<ProgressSource, Integer> credits, String memberId,
                                  String victim, long now, int pointCapacity) {
        if (!rules.enabled() || now <= 0) return null;
        // A single action can earn direct, mission and completion credit. Eligibility is fixed for all three.
        int before = level(rules);
        long today = day(rules, now);
        boolean contributed = false;
        int points = 0;
        List<Objective> completed = new ArrayList<>();
        for (Map.Entry<ProgressSource, Integer> credit : credits.entrySet()) {
            ProgressSource source = credit.getKey();
            Source rule = rules.getSources().get(source);
            if (rule == null || credit.getValue() <= 0) continue;
            String enemy = source == ProgressSource.ENEMY_KILLS ? victim : null;
            if (source == ProgressSource.ENEMY_KILLS && (enemy == null || enemy.equals(memberId))) continue;
            if ((!rules.isLevelsEnabled() || rule.getXp() == 0) && !canAdvance(rules, source, before, today)) continue;
            int units = accept(rules, source, rule, memberId, credit.getValue(), enemy, today, now);
            if (units == 0) continue;
            contributed = true;
            if (!rules.isQuestsEnabled()) continue;
            for (Quest quest : rules.getQuests()) {
                if (quest.getSource() != source || quest.getMinimumLevel() > before) continue;
                Window window = windows.computeIfAbsent(quest.getId(), ignored -> new Window());
                if (!window.advance(rules, quest, memberId, units, start(quest, today))) continue;
                if (!rules.isLevelsEnabled()) window.rewardXp = 0;
                window.rewardPoints = Math.min(window.rewardPoints, pointCapacity - points);
                points += window.rewardPoints;
                xp = sum(xp, window.rewardXp);
                completed.add(objective(rules, quest, before, window, memberId, today));
            }
        }
        if (!contributed) return null;
        int level = rules.level(xp);
        int first = Math.max(before, rewardedLevel) + 1;
        rewardedLevel = Math.max(rewardedLevel, level);
        if (first > level && completed.isEmpty()) return null;
        for (int i = first; i <= level; i++) {
            points += Math.min(rules.getLevels().get(i - 1).getPoints(), pointCapacity - points);
        }
        return new Award(points, first, level, Collections.unmodifiableList(completed));
    }

    private boolean canAdvance(ProgressionSettings rules, ProgressSource source, int level, long today) {
        if (!rules.isQuestsEnabled()) return false;
        for (Quest quest : rules.getQuests()) {
            if (quest.getSource() != source || quest.getMinimumLevel() > level) continue;
            Window window = rules.getSeason().equals(season) ? windows.get(quest.getId()) : null;
            long period = start(quest, today);
            if (window == null || period > window.start || (period == window.start && !window.complete)) return true;
        }
        return false;
    }

    private int accept(ProgressionSettings rules, ProgressSource source, Source rule, String memberId,
                       int amount, String victim, long today, long now) {
        if (!rules.getSeason().equals(season)) {
            season = rules.getSeason();
            xp = 0;
            rewardedLevel = 0;
            members.clear();
            victims.clear();
            windows.clear();
        }

        if (victim != null && rules.getVictimCooldown() > 0) {
            Long last = victims.get(victim);
            if (last != null && now - last < rules.getVictimCooldown()) return 0;
        }
        Member member = members.computeIfAbsent(memberId, ignored -> new Member());
        Counter counter = member.sources.computeIfAbsent(source.key(), ignored -> new Counter());
        int units = counter.accept(rule, amount, today, now);
        if (units == 0) return 0;
        if (victim != null && rules.getVictimCooldown() > 0) {
            victims.values().removeIf(last -> now - last >= rules.getVictimCooldown());
            victims.put(victim, now);
        }

        long earned = rules.isLevelsEnabled() ? (long) rule.getXp() * units : 0;
        member.xp = sum(member.xp, earned);
        xp = sum(xp, earned);
        return units;
    }

    private static long sum(long current, long amount) {
        return current + Math.min(Long.MAX_VALUE - current, amount);
    }

    public synchronized int level(ProgressionSettings rules) {
        return rules.level(totalXp(rules));
    }

    public synchronized long totalXp(ProgressionSettings rules) {
        return rules.isLevelsEnabled() && rules.getSeason().equals(season) ? xp : 0;
    }

    public synchronized long memberXp(ProgressionSettings rules, String memberId) {
        Member member = members.get(memberId);
        return member != null && rules.isLevelsEnabled() && rules.getSeason().equals(season) ? member.xp : 0;
    }

    public synchronized View view(ProgressionSettings rules, String memberId, long now) {
        boolean current = rules.getSeason().equals(season);
        int level = level(rules);
        int next = rules.isLevelsEnabled() && level < rules.getLevels().size()
                ? rules.getLevels().get(level).getXp() : 0;
        List<Objective> objectives = new ArrayList<>();
        if (rules.isQuestsEnabled()) {
            long today = day(rules, now);
            for (Quest quest : rules.getQuests()) {
                Window window = current ? windows.get(quest.getId()) : null;
                objectives.add(objective(rules, quest, level, window, memberId, today));
            }
        }
        return new View(totalXp(rules), memberXp(rules, memberId), level, next,
                Collections.unmodifiableList(objectives));
    }

    private static Objective objective(ProgressionSettings rules, Quest quest, int level, Window window,
                                       String memberId, long today) {
        long start = start(quest, today);
        boolean active = window != null && window.start == start;
        boolean complete = active && window.complete;
        int streak = window == null ? 0 : window.streakAt(start, days(quest));
        boolean pinned = active && window.target > 0;
        int target = pinned ? window.target : quest.getTarget();
        if (active && !pinned) target = complete ? window.progress : Math.max(target, window.progress + 1);
        int reward = pinned ? window.rewardXp : questXp(rules, quest, complete ? streak - 1 : streak);
        if (!rules.isLevelsEnabled() && !complete) reward = 0;
        long reset = LocalDate.ofEpochDay(start + days(quest)).atStartOfDay(rules.getZone()).toInstant().toEpochMilli();
        return new Objective(quest, target, active ? window.progress : 0,
                active ? window.contributions.getOrDefault(memberId, 0) : 0,
                streak, complete, level < quest.getMinimumLevel(), reset, reward,
                pinned ? window.rewardPoints : quest.getPoints());
    }

    private static int questXp(ProgressionSettings rules, Quest quest, int streak) {
        return quest.getXp() + rules.getStreakBonus() * Math.min(rules.getStreakLimit(), streak);
    }

    private static long day(ProgressionSettings settings, long now) {
        return Instant.ofEpochMilli(now).atZone(settings.getZone()).toLocalDate().toEpochDay();
    }

    private static long start(Quest quest, long today) {
        return quest.isWeekly() ? today - LocalDate.ofEpochDay(today).getDayOfWeek().getValue() + 1 : today;
    }

    private static int days(Quest quest) {
        return quest.isWeekly() ? 7 : 1;
    }

    public synchronized boolean isEmpty() {
        return season == null;
    }

    public synchronized FactionProgress copy() {
        FactionProgress copy = new FactionProgress();
        copy.season = season;
        copy.xp = xp;
        copy.rewardedLevel = rewardedLevel;
        copy.victims.putAll(victims);
        members.forEach((id, member) -> {
            Member target = new Member();
            target.xp = member.xp;
            member.sources.forEach((key, counter) -> {
                Counter saved = new Counter();
                saved.day = counter.day;
                saved.units = counter.units;
                saved.last = counter.last;
                target.sources.put(key, saved);
            });
            copy.members.put(id, target);
        });
        windows.forEach((id, window) -> {
            Window saved = new Window();
            saved.start = window.start;
            saved.complete = window.complete;
            saved.progress = window.progress;
            saved.streak = window.streak;
            saved.target = window.target;
            saved.rewardXp = window.rewardXp;
            saved.rewardPoints = window.rewardPoints;
            saved.contributions.putAll(window.contributions);
            copy.windows.put(id, saved);
        });
        return copy;
    }

    public boolean isValid() {
        if (!ProgressionSettings.validId(season) || xp < 0 || rewardedLevel < 0 || rewardedLevel > 100
                || members == null || victims == null || windows == null) return false;
        for (Map.Entry<String, Long> entry : victims.entrySet()) {
            if (!validPlayer(entry.getKey()) || entry.getValue() == null || entry.getValue() <= 0) return false;
        }
        for (Map.Entry<String, Member> entry : members.entrySet()) {
            Member member = entry.getValue();
            if (!validPlayer(entry.getKey()) || member == null || member.xp < 0 || member.xp > xp
                    || member.sources == null) return false;
            for (Map.Entry<String, Counter> source : member.sources.entrySet()) {
                Counter counter = source.getValue();
                if (!ProgressionSettings.validId(source.getKey()) || counter == null || counter.day < 0
                        || counter.last <= 0 || counter.units <= 0 || counter.units > 1000000) return false;
            }
        }
        for (Map.Entry<String, Window> entry : windows.entrySet()) {
            Window window = entry.getValue();
            if (!ProgressionSettings.validId(entry.getKey()) || window == null || window.start < 0
                    || window.streak < 0 || window.streak > window.start + 1 || (window.complete && window.streak == 0)
                    || window.contributions == null || window.progress <= 0 || window.progress > 10000000) return false;
            if (window.target < 0 || window.target > 10000000 || window.rewardXp < 0 || window.rewardXp > 20000000
                    || window.rewardPoints < 0 || window.rewardPoints > 1000000) return false;
            if (window.target == 0 && (window.rewardXp != 0 || window.rewardPoints != 0
                    || (!window.complete && window.progress == 10000000))) return false;
            if (window.target > 0 && (window.progress > window.target
                    || window.complete != (window.progress == window.target))) return false;
            long total = 0;
            for (Map.Entry<String, Integer> contribution : window.contributions.entrySet()) {
                if (!members.containsKey(contribution.getKey()) || contribution.getValue() == null
                        || contribution.getValue() <= 0) return false;
                total += contribution.getValue();
            }
            if (total != window.progress) return false;
        }
        return true;
    }

    private static boolean validPlayer(String id) {
        if (id == null || id.length() != 36) return false;
        try {
            return UUID.fromString(id).toString().equals(id);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }
}
