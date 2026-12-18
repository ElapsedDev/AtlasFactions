package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.progression.FactionProgress;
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
        view = faction.getProgress().view(rules, memberId, now);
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

    private String label(String key) {
        return labels.getOrDefault(key, key);
    }
}
