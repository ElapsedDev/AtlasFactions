package com.massivecraft.factions.modules.progression;

import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RewardSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.config.settings.RewardSettings.Perk;
import lombok.Value;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class PerkSelection {

    private List<String> selected = new ArrayList<>();
    private long nextChange;

    public enum Result {
        ACTIVATED, RESET, LOCKED, FULL, CONFLICT, COOLDOWN, EMPTY, RAID, DENIED, AVAILABLE
    }

    @Value
    public static class Choice {
        Perk perk;
        boolean unlocked;
        boolean active;
        Result availability;

        public boolean canActivate() {
            return availability == Result.AVAILABLE;
        }
    }

    @Value
    public static class View {
        int slots;
        long nextChange;
        List<Choice> choices;
    }

    private static boolean unlocked(Perk perk, int level, Predicate<String> earned) {
        return perk.getMinimumLevel() <= level
                && (perk.getAchievement().isEmpty() || earned.test(perk.getAchievement()));
    }

    // Re-evaluate every dependency on reads so reloading a smaller slot limit cannot leave extra bonuses.
    private Map<Effect, Perk> active(RewardSettings rules, int level, Predicate<String> earned) {
        Map<Effect, Perk> active = new EnumMap<>(Effect.class);
        for (String id : selected) {
            if (active.size() >= rules.slotsAt(level)) break;
            Perk perk = rules.getPerks().get(id);
            if (perk != null && unlocked(perk, level, earned)) active.putIfAbsent(perk.getEffect(), perk);
        }
        return active;
    }

    int bonus(RewardSettings rules, int level, Predicate<String> earned, Effect effect) {
        Perk perk = active(rules, level, earned).get(effect);
        return perk == null ? 0 : perk.getBonus();
    }

    private Result availability(Perk perk, boolean eligible, Map<Effect, Perk> active, int slots,
                                long now, boolean raidLocked) {
        if (raidLocked) return Result.RAID;
        if (now < nextChange) return Result.COOLDOWN;
        if (!eligible) return Result.LOCKED;
        if (active.containsKey(perk.getEffect())) return Result.CONFLICT;
        if (active.size() >= slots) return Result.FULL;
        return Result.AVAILABLE;
    }

    View view(RewardSettings rules, int level, Predicate<String> earned, long now, boolean raiding) {
        Map<Effect, Perk> active = active(rules, level, earned);
        List<Choice> choices = new ArrayList<>();
        for (Perk perk : rules.getPerks().values()) {
            boolean eligible = unlocked(perk, level, earned);
            Result result = availability(perk, eligible, active, rules.slotsAt(level), now, raiding && rules.isRaidLock());
            choices.add(new Choice(perk, eligible, active.get(perk.getEffect()) == perk, result));
        }
        return new View(rules.slotsAt(level), nextChange, Collections.unmodifiableList(choices));
    }

    Result change(RewardSettings rules, int level, Predicate<String> earned, String id, long now, boolean raiding) {
        boolean raidLocked = raiding && rules.isRaidLock();
        if (id == null) {
            if (raidLocked) return Result.RAID;
            if (now < nextChange) return Result.COOLDOWN;
            if (selected.isEmpty()) return Result.EMPTY;
            selected.clear();
        } else {
            Perk perk = rules.getPerks().get(id);
            if (perk == null) return Result.LOCKED;
            Map<Effect, Perk> active = active(rules, level, earned);
            Result result = availability(perk, unlocked(perk, level, earned), active, rules.slotsAt(level), now, raidLocked);
            if (result != Result.AVAILABLE) return result;
            selected.removeIf(old -> !active.containsValue(rules.getPerks().get(old)));
            selected.add(id);
        }
        nextChange = now + rules.getChangeCooldown();
        return id == null ? Result.RESET : Result.ACTIVATED;
    }

    PerkSelection copy() {
        PerkSelection copy = new PerkSelection();
        copy.selected.addAll(selected);
        copy.nextChange = nextChange;
        return copy;
    }

    boolean valid() {
        if (nextChange <= 0 || selected == null || selected.size() > Effect.values().length
                || new HashSet<>(selected).size() != selected.size()) return false;
        for (String id : selected) if (!ProgressionSettings.validId(id)) return false;
        return true;
    }
}
