package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.tag.TagResolver;
import com.massivecraft.factions.message.AtlasMessage;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CmdShow extends FCommand {

    public CmdShow() {
        addAlias("show");
        addAlias("who");

        // this.requiredArgs.add("");
        this.optionalArgs.put("faction tag", "yours");

        this.requirements = new CommandRequirements.Builder(Permission.SHOW).build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction faction = context.faction;
        if (context.argIsSet(0))
            faction = context.argAsFaction(0);

        if (faction == null)
            return;

        if (context.fPlayer != null && !context.player.hasPermission("factions.show.bypassexempt") && AtlasConfig.getInstance().getFaction().getShowExempt().contains(faction.getTag())) {
            TL.COMMAND_SHOW_EXEMPT.send(context.player);
            return;
        }

        List<String> show = AtlasConfig.getInstance().getFaction().getShow();
        boolean antiTracker = AtlasConfig.getInstance().getFaction().isAntiTracker();
        List<String> antiTrackerPlaceholders = AtlasConfig.getInstance().getFaction().getAntiTrackerPlaceholders();

        if (!faction.isNormal()) {
            String tag = faction.getTag(context.fPlayer);
            // send header and that's all
            String header = show.get(0);

            if (TagResolver.hasHeader(header)) {
                TL.message(context.player, FactionsPlugin.getInstance().getTextUtil().titleize(tag));
            } else {
                TL.message(context.player, FactionsPlugin.getInstance().getTextUtil().parse(
                        TagResolver.parsePlain(faction, context.fPlayer, header)
                ));
            }
            return; // we only show header for non-normal factions
        }

        for (String raw : show) {

            if (antiTracker && !faction.getId().equals(context.faction.getId())) {
                for (String placeholder : antiTrackerPlaceholders) {
                    raw.replace(placeholder, "???");
                }
            }

            String parsed = TagResolver.parsePlain(faction, context.fPlayer, raw); // use relations

            if (parsed == null) {
                continue; // Due to minimal f show.
            }

            if (context.fPlayer != null) {
                parsed = TagResolver.parsePlaceholders(context.player, parsed);
            }

            if (TagResolver.hasFancy(parsed)) {
                List<AtlasMessage> fancy = TagResolver.parseFancy(faction, context.fPlayer, parsed);
                if (fancy != null) context.sendMessage(fancy);
                continue;
            }
            if (!parsed.contains("{notFrozen}") && !parsed.contains("{notPermanent}")) {
                if (parsed.contains("{ig}")) {
                    // replaces all variables with no home TL
                    parsed = parsed.substring(0, parsed.indexOf("{ig}")) + TL.COMMAND_SHOW_NOHOME.toString();
                }
                if (parsed.contains("%")) {
                    parsed = parsed.replaceAll("%", ""); // Just in case it got in there before we disallowed it.
                }
                TL.message(context.player, FactionsPlugin.getInstance().getTextUtil().parse(parsed));
            }
        }
        ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
        if (faction instanceof MemoryFaction && rules.getRewards().isAchievementsEnabled()
                && rules.getRewards().isShowcase()) {
            Set<String> honors = new LinkedHashSet<>();
            for (AchievementHistory.Entry entry : ((MemoryFaction) faction).getProgress()
                    .view(rules, null, GameTime.millis()).getAchievements()) {
                if (!entry.isComplete()) continue;
                honors.add(entry.getAchievement().getBadge());
                honors.add(entry.getAchievement().getTitle());
            }
            honors.remove("");
            if (!honors.isEmpty()) TL.PROGRESSION_SHOWCASE.send(context.player,
                    new Refactor("<honors>", String.join(" · ", honors)));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHOW_COMMANDDESCRIPTION;
    }

}
