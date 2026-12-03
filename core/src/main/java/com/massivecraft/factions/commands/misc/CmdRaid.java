package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.Times;

public class CmdRaid extends FCommand {

    public CmdRaid() {
        super();
        addAlias("raid");
        addAlias("raidtimer");

        this.requirements = new CommandRequirements.Builder(Permission.RAID_TIMER)
                .memberOnly()
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (context.fPlayer.isAdminBypassing()) {
            for (Faction faction : Factions.getInstance().getAllFactions()) {

                if (!faction.isCurrentlyRaiding()) continue;

                TL.message(context.player, AtlasConfig.getInstance().getRaid().getInfoMessages(),
                        new Refactor("<phase>", faction.getRaiding().getPhase().getName()),
                        new Refactor("<victim>", faction.getRaiding().getTag()),
                        new Refactor("<time>", Times.getDurationBreakdown(((long) (AtlasConfig.getInstance().getRaid().getDefaultPhase()) * 60 * 1000) - (System.currentTimeMillis() - faction.getRaiding().getRaidTimer()))));
            }
            return;
        }

        if (context.faction.isCurrentlyRaiding()) {

            TL.message(context.player, AtlasConfig.getInstance().getRaid().getInfoMessages(),
                    new Refactor("<phase>", context.faction.getRaiding().getPhase().getName()),
                    new Refactor("<victim>", context.faction.getRaiding().getTag()),
                    new Refactor("<time>", Times.getDurationBreakdown(((long) (AtlasConfig.getInstance().getRaid().getDefaultPhase()) * 60 * 1000) - (System.currentTimeMillis() - context.faction.getRaiding().getRaidTimer()))));
        } else {
            TL.COMMAND_RAID_EMPTY.send(context.player);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAID_DESCRIPTION;
    }
}
