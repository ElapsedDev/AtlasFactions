package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Achievement;
import com.massivecraft.factions.config.settings.RewardSettings.Perk;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.util.Times;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class ProgressionDisplay {

    private final ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
    private final Map<String, String> labels = AtlasConfig.getInstance().getMenu().getStatsLabels();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final long now = GameTime.millis();
    private final FactionProgress.View view;

    ProgressionDisplay(MemoryFaction faction, String memberId) {
        boolean raiding = false;
        if (rules.getRewards().isPerksEnabled() && rules.getRewards().isRaidLock()) {
            synchronized (Factions.getInstance()) {
                raiding = faction.isCurrentlyRaiding() || faction.isRaidTimerActive();
            }
        }
        view = faction.getProgress().view(rules, memberId, now, raiding);
    }

    List<Integer> levels() {
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i <= rules.getLevels().size(); i++) rows.add(i);
        return rows;
    }

    ItemStack level(int number) {
        if (number == 0) {
            String remaining = view.getNextLevelXp() == 0 ? label("max-level")
                    : Long.toString(view.getNextLevelXp() - view.getXp());
            return items.create(ItemIcons.LEVEL_SUMMARY, new Refactor("<season>", rules.getSeason()),
                    new Refactor("<level>", view.getLevel()), new Refactor("<xp>", view.getXp()),
                    new Refactor("<personal>", view.getPersonalXp()), new Refactor("<remaining>", remaining));
        }
        ProgressionSettings.Level level = rules.getLevels().get(number - 1);
        return items.create(ItemIcons.LEVEL_ENTRY, new Refactor("<level>", number),
                new Refactor("<name>", level.getName()), new Refactor("<xp>", level.getXp()),
                new Refactor("<points>", level.getPoints()),
                new Refactor("<status>", label(number <= view.getLevel() ? "unlocked" : "locked")));
    }

    List<FactionProgress.Objective> quests() {
        return view.getObjectives();
    }

    ItemStack quest(FactionProgress.Objective objective) {
        ProgressionSettings.Quest quest = objective.getQuest();
        String status = objective.isComplete() ? "complete" : objective.isLocked() ? "locked" : "active";
        return items.create(ItemIcons.QUEST_ENTRY, new Refactor("<name>", quest.getName()),
                new Refactor("<period>", label(quest.isWeekly() ? "weekly" : "daily")),
                new Refactor("<status>", label(status)), new Refactor("<source>", label(quest.getSource().key())),
                new Refactor("<progress>", objective.getProgress()), new Refactor("<target>", objective.getTarget()),
                new Refactor("<personal>", objective.getPersonal()), new Refactor("<level>", quest.getMinimumLevel()),
                new Refactor("<streak>", objective.getStreak()), new Refactor("<xp>", objective.getRewardXp()),
                new Refactor("<points>", objective.getRewardPoints()),
                new Refactor("<remaining>", Times.getDurationBreakdown(objective.getResetsAt() - now)));
    }

    List<AchievementHistory.Entry> achievements(String filter) {
        List<AchievementHistory.Entry> entries = new ArrayList<>(view.getAchievements());
        if ("completed".equalsIgnoreCase(filter)) entries.removeIf(entry -> !entry.isComplete());
        if ("progress".equalsIgnoreCase(filter)) entries.removeIf(AchievementHistory.Entry::isComplete);
        return entries;
    }

    ItemStack achievement(AchievementHistory.Entry entry) {
        Achievement rule = entry.getAchievement();
        return items.create(ItemIcons.ACHIEVEMENT_ENTRY, new Refactor("<name>", rule.getName()),
                new Refactor("<tier>", rule.getTier()), new Refactor("<source>", label(rule.getSource())),
                new Refactor("<status>", label(entry.isComplete() ? "complete" : "active")),
                new Refactor("<scope>", label(entry.isPermanent() ? "permanent" : "seasonal")),
                new Refactor("<target>", entry.getTarget()), new Refactor("<progress>", entry.getProgress()),
                new Refactor("<personal>", entry.getPersonal()), new Refactor("<xp>", entry.getRewardXp()),
                new Refactor("<points>", entry.getRewardPoints()), new Refactor("<badge>", rule.getBadge()),
                new Refactor("<title>", rule.getTitle()));
    }

    List<PerkSelection.Choice> perks(String filter) {
        List<PerkSelection.Choice> choices = new ArrayList<>(view.getPerks().getChoices());
        if ("active".equalsIgnoreCase(filter)) choices.removeIf(choice -> !choice.isActive());
        return choices;
    }

    ItemStack perk(PerkSelection.Choice choice, boolean manage, boolean allowed) {
        Perk rule = choice.getPerk();
        PerkSelection.View perks = view.getPerks();
        String status = choice.isActive() ? "active" : choice.isUnlocked() ? "unlocked" : "locked";
        long used = perks.getChoices().stream().filter(PerkSelection.Choice::isActive).count();
        String remaining = perks.getNextChange() <= now ? label("ready")
                : Times.getDurationBreakdown(perks.getNextChange() - now);
        String action = "";
        if (!manage) {
            action = label("perk-view-only");
        } else if (choice.isUnlocked() && !choice.isActive()) {
            action = allowed ? action(choice) : label("perk-restricted");
        }
        String requirement = rule.getAchievement().isEmpty() ? "" : label("requires-achievement");
        return items.create(ItemIcons.PERK_ENTRY, new Refactor("<name>", rule.getName()),
                new Refactor("<id>", rule.getId()), new Refactor("<category>", rule.getCategory()),
                new Refactor("<status>", label(status)), new Refactor("<level>", rule.getMinimumLevel()),
                new Refactor("<requirement>", requirement), new Refactor("<effect>", label(rule.getEffect().key())),
                new Refactor("<bonus>", rule.getBonus()), new Refactor("<slots>", perks.getSlots()),
                new Refactor("<used>", used), new Refactor("<remaining>", remaining), new Refactor("<action>", action));
    }

    private String action(PerkSelection.Choice choice) {
        switch (choice.getAvailability()) {
            case AVAILABLE: return label("activate");
            case FULL: return label("perk-full");
            case CONFLICT: return label("perk-conflict");
            case COOLDOWN: return label("perk-cooldown");
            case RAID: return label("perk-raid");
            default: return "";
        }
    }

    private String label(String key) {
        return labels.getOrDefault(key, key);
    }
}
