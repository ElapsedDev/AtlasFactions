package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings.Quest;
import com.massivecraft.factions.config.settings.ProgressionSettings.Source;
import com.massivecraft.factions.config.settings.RewardSettings.Achievement;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import lombok.AllArgsConstructor;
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

    private Map<String, AchievementHistory> achievements;
    private PerkSelection perks;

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
    @AllArgsConstructor
    public static class View {
        long xp;
        long personalXp;
        int level;
        int nextLevelXp;
        List<Objective> objectives;
        List<AchievementHistory.Entry> achievements;
        PerkSelection.View perks;

        public View(long xp, long personalXp, int level, int nextLevelXp, List<Objective> objectives) {
            this(xp, personalXp, level, nextLevelXp, objectives, Collections.emptyList(), null);
        }
    }

    @Value
    @AllArgsConstructor
    public static class Award {
        int points;
        int firstLevel;
        int lastLevel;
        List<Objective> completed;
        List<AchievementHistory.Entry> unlocked;

        public Award(int points, int firstLevel, int lastLevel, List<Objective> completed) {
            this(points, firstLevel, lastLevel, completed, Collections.emptyList());
        }
    }

    private static final class Member {
        private long xp;
        private final Map<String, Counter> sources = new HashMap<>();
    }

    private static final class Counter {
        private long day;
        private long last;
        private int units;

        private int accept(Source rule, int limit, int amount, long today, long now) {
            if (today < day || (last > 0 && now - last < rule.getCooldown())) return 0;
            if (today > day) {
                units = 0;
                day = today;
            }
            int accepted = Math.min(limit - units, amount);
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

        private boolean advance(ProgressionSettings rules, Quest quest, String member, int units, long period, int bonus) {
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
                rewardXp = boosted(questXp(rules, quest, streak), bonus);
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
        Map<String, Integer> signals = new HashMap<>();
        int questBonus = bonus(rules, Effect.QUEST_XP);
        int points = 0;
        List<Objective> completed = new ArrayList<>();
        for (Map.Entry<ProgressSource, Integer> credit : credits.entrySet()) {
            ProgressSource source = credit.getKey();
            Source rule = rules.getSources().get(source);
            if (rule == null || credit.getValue() <= 0) continue;
            String enemy = source == ProgressSource.ENEMY_KILLS ? victim : null;
            if (source == ProgressSource.ENEMY_KILLS && (enemy == null || enemy.equals(memberId))) continue;
            if ((!rules.isLevelsEnabled() || rule.getXp() == 0) && !canAdvance(rules, source, before, today)
                    && !canAdvanceAchievement(rules, source.key(), memberId, credit.getValue())) continue;
            int units = accept(rules, source, rule, memberId, credit.getValue(), enemy, today, now);
            if (units == 0) continue;
            signals.put(source.key(), units);
            signals.put("contributors", 1);
            if (!rules.isQuestsEnabled()) continue;
            for (Quest quest : rules.getQuests()) {
                if (quest.getSource() != source || quest.getMinimumLevel() > before) continue;
                Window window = windows.computeIfAbsent(quest.getId(), ignored -> new Window());
                if (!window.advance(rules, quest, memberId, units, start(quest, today), questBonus)) continue;
                if (!rules.isLevelsEnabled()) window.rewardXp = 0;
                window.rewardPoints = Math.min(window.rewardPoints, pointCapacity - points);
                points += window.rewardPoints;
                xp = sum(xp, window.rewardXp);
                completed.add(objective(rules, quest, before, window, memberId, today, questBonus));
                signals.merge("quests", 1, Integer::sum);
                signals.merge("quest-streak", window.streak, Math::max);
            }
        }
        if (signals.isEmpty()) return null;
        return reward(rules, before, signals, memberId, now, points, pointCapacity, completed);
    }

    private boolean canAdvanceAchievement(ProgressionSettings rules, String source, String memberId, int units) {
        boolean current = rules.getSeason().equals(season);
        for (Achievement rule : rules.getRewards().getAchievements().values()) {
            boolean contributor = memberId != null && "contributors".equals(rule.getSource());
            if (!contributor && !rule.getSource().equals(source)) continue;
            AchievementHistory saved = achievements == null ? null : achievements.get(rule.getId());
            if (saved == null || !saved.visibleIn(current) || saved.canAdvance(rule, memberId, units)) return true;
        }
        return false;
    }

    synchronized Award top(ProgressionSettings rules, int minutes, long now, int capacity) {
        if (minutes <= 0 || now <= 0 || !canAdvanceAchievement(rules, "top-minutes", null, minutes)) return null;
        startSeason(rules);
        return reward(rules, level(rules), Collections.singletonMap("top-minutes", minutes),
                null, now, 0, capacity, Collections.emptyList());
    }

    private Award reward(ProgressionSettings rules, int before, Map<String, Integer> signals, String member,
                         long now, int points, int pointCapacity, List<Objective> completed) {
        List<AchievementHistory.Entry> unlocked = new ArrayList<>();
        if (rules.getRewards().isAchievementsEnabled()) {
            points += unlock(rules, signals, member, now, pointCapacity - points, unlocked);
            // A level milestone can itself grant enough XP to reach the next level.
            int checked = 0;
            while (checked < rules.level(xp)) {
                checked = rules.level(xp);
                points += unlock(rules, Collections.singletonMap("level", checked), member,
                        now, pointCapacity - points, unlocked);
            }
        }
        int level = rules.level(xp);
        int first = Math.max(before, rewardedLevel) + 1;
        rewardedLevel = Math.max(rewardedLevel, level);
        if (first > level && completed.isEmpty() && unlocked.isEmpty()) return null;
        for (int i = first; i <= level; i++) {
            points += Math.min(rules.getLevels().get(i - 1).getPoints(), pointCapacity - points);
        }
        return new Award(points, first, level, Collections.unmodifiableList(completed),
                Collections.unmodifiableList(unlocked));
    }

    private int unlock(ProgressionSettings rules, Map<String, Integer> signals, String member, long now,
                       int capacity, List<AchievementHistory.Entry> unlocked) {
        int points = 0;
        for (Achievement rule : rules.getRewards().getAchievements().values()) {
            Integer units = signals.get(rule.getSource());
            if (units == null) continue;
            if (achievements == null) achievements = new HashMap<>();
            AchievementHistory history = achievements.computeIfAbsent(rule.getId(), ignored -> new AchievementHistory(rule));
            if (!history.advance(rule, member, units, rules.isLevelsEnabled(), capacity - points, now)) continue;
            AchievementHistory.Entry entry = history.entry(rule, member, rules.isLevelsEnabled());
            unlocked.add(entry);
            xp = sum(xp, entry.getRewardXp());
            points += entry.getRewardPoints();
        }
        return points;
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

    private void startSeason(ProgressionSettings rules) {
        if (!rules.getSeason().equals(season)) {
            season = rules.getSeason();
            xp = 0;
            rewardedLevel = 0;
            members.clear();
            victims.clear();
            windows.clear();
            perks = null;
            if (achievements != null) achievements.values().removeIf(history -> !history.visibleIn(false));
        }
    }

    private int accept(ProgressionSettings rules, ProgressSource source, Source rule, String memberId,
                       int amount, String victim, long today, long now) {
        startSeason(rules);
        if (victim != null && rules.getVictimCooldown() > 0) {
            Long last = victims.get(victim);
            if (last != null && now - last < rules.getVictimCooldown()) return 0;
        }
        Member member = members.computeIfAbsent(memberId, ignored -> new Member());
        Counter counter = member.sources.computeIfAbsent(source.key(), ignored -> new Counter());
        int limit = Math.min(1000000, boosted(rule.getDailyLimit(), bonus(rules, Effect.DAILY_LIMIT)));
        int units = counter.accept(rule, limit, amount, today, now);
        if (units == 0) return 0;
        if (victim != null && rules.getVictimCooldown() > 0) {
            victims.values().removeIf(last -> now - last >= rules.getVictimCooldown());
            victims.put(victim, now);
        }

        int percent = 0;
        if (source == ProgressSource.WALL_CHECKS || source == ProgressSource.BUFFER_CHECKS) {
            percent = bonus(rules, Effect.CHECK_XP);
        } else if (source == ProgressSource.RAID_HITS) {
            percent = bonus(rules, Effect.RAID_XP);
        }
        long earned = rules.isLevelsEnabled() ? (long) boosted(rule.getXp(), percent) * units : 0;
        member.xp = sum(member.xp, earned);
        xp = sum(xp, earned);
        return units;
    }

    private static int boosted(int value, int percent) {
        return value + (int) ((value * (long) percent + 50) / 100);
    }

    private boolean earned(ProgressionSettings rules, String id) {
        Achievement rule = rules.getRewards().getAchievements().get(id);
        AchievementHistory saved = achievements == null ? null : achievements.get(id);
        return rule != null && saved != null && saved.matches(rule) && saved.complete()
                && saved.visibleIn(rules.getSeason().equals(season));
    }

    public synchronized int bonus(ProgressionSettings rules, Effect effect) {
        if (!rules.getRewards().isPerksEnabled() || perks == null || !rules.getSeason().equals(season)) return 0;
        return perks.bonus(rules.getRewards(), level(rules), id -> earned(rules, id), effect);
    }

    public synchronized PerkSelection.Result changePerk(ProgressionSettings rules, String id, long now, boolean raiding) {
        if (!rules.getRewards().isPerksEnabled() || now <= 0) return PerkSelection.Result.LOCKED;
        PerkSelection current = perks != null && rules.getSeason().equals(season) ? perks : new PerkSelection();
        PerkSelection.Result result = current.change(rules.getRewards(), level(rules),
                key -> earned(rules, key), id, now, raiding);
        if (result == PerkSelection.Result.ACTIVATED || result == PerkSelection.Result.RESET) {
            startSeason(rules);
            perks = current;
        }
        return result;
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

    public View view(ProgressionSettings rules, String memberId, long now) {
        return view(rules, memberId, now, false);
    }

    public synchronized View view(ProgressionSettings rules, String memberId, long now, boolean raiding) {
        boolean current = rules.getSeason().equals(season);
        int level = level(rules);
        int next = rules.isLevelsEnabled() && level < rules.getLevels().size()
                ? rules.getLevels().get(level).getXp() : 0;
        List<Objective> objectives = new ArrayList<>();
        if (rules.isQuestsEnabled()) {
            long today = day(rules, now);
            int questBonus = bonus(rules, Effect.QUEST_XP);
            for (Quest quest : rules.getQuests()) {
                Window window = current ? windows.get(quest.getId()) : null;
                objectives.add(objective(rules, quest, level, window, memberId, today, questBonus));
            }
        }
        List<AchievementHistory.Entry> entries = new ArrayList<>();
        for (Achievement rule : rules.getRewards().getAchievements().values()) {
            AchievementHistory saved = achievements == null ? null : achievements.get(rule.getId());
            if (saved != null && !saved.visibleIn(current)) saved = null;
            if (saved != null && !saved.matches(rule)) continue;
            if (rule.isHidden() && (saved == null || !saved.complete())) continue;
            if (saved == null) saved = new AchievementHistory(rule);
            entries.add(saved.entry(rule, memberId, rules.isLevelsEnabled()));
        }
        PerkSelection.View choices = null;
        if (rules.getRewards().isPerksEnabled()) {
            PerkSelection active = current && perks != null ? perks : new PerkSelection();
            choices = active.view(rules.getRewards(), level, id -> earned(rules, id), now, raiding);
        }
        return new View(totalXp(rules), memberXp(rules, memberId), level, next,
                Collections.unmodifiableList(objectives), Collections.unmodifiableList(entries), choices);
    }

    private static Objective objective(ProgressionSettings rules, Quest quest, int level, Window window,
                                       String memberId, long today, int bonus) {
        long start = start(quest, today);
        boolean active = window != null && window.start == start;
        boolean complete = active && window.complete;
        int streak = window == null ? 0 : window.streakAt(start, days(quest));
        boolean pinned = active && window.target > 0;
        int target = pinned ? window.target : quest.getTarget();
        if (active && !pinned) target = complete ? window.progress : Math.max(target, window.progress + 1);
        int reward = pinned ? window.rewardXp : boosted(questXp(rules, quest, complete ? streak - 1 : streak), bonus);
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
        if (achievements != null) {
            copy.achievements = new HashMap<>();
            achievements.forEach((id, history) -> copy.achievements.put(id, history.copy()));
        }
        if (perks != null) copy.perks = perks.copy();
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
        if (perks != null && !perks.valid()) return false;
        if (achievements != null) {
            for (Map.Entry<String, AchievementHistory> entry : achievements.entrySet()) {
                if (!ProgressionSettings.validId(entry.getKey()) || entry.getValue() == null
                        || !entry.getValue().valid()) return false;
            }
        }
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
            if (window.target < 0 || window.target > 10000000 || window.rewardXp < 0 || window.rewardXp > 40000000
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

    static boolean validPlayer(String id) {
        if (id == null || id.length() != 36) return false;
        try {
            return UUID.fromString(id).toString().equals(id);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }
}
