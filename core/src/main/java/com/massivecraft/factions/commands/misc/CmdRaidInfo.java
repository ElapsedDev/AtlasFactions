package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.Times;

public class CmdRaidInfo extends FCommand {

    public CmdRaidInfo() {
            super();
        addAlias("raidinfo");

        this.requiredArgs.add("faction");

        this.requirements = new CommandRequirements.Builder(Permission.RAID_TIMER)
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        Faction faction = context.argAsFaction(0);

        boolean isOnGrace;

        if (faction.getPreviousRaid() == 0) {
            isOnGrace = false;
        } else {
            isOnGrace = System.currentTimeMillis() - faction.getPreviousRaid() <= AtlasConfig.getInstance().getRaid().getCooldown();
        }

        TL.message(context.player, AtlasConfig.getInstance().getFaction().getFactionRaidStatus(),
                new Refactor("<raiding>", faction.isCurrentlyRaiding() ? faction.getRaiding().getTag() : "N/A"),
                new Refactor("<raider>", faction.isRaidTimerActive() ? faction.getRaider().getTag() : "N/A"),
                new Refactor("<grace>", isOnGrace ? Times.getDurationBreakdown((faction.getPreviousRaid() + AtlasConfig.getInstance().getRaid().getCooldown()) - System.currentTimeMillis()) : "Disabled"));

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAIDINFO_DESCRIPTION;
    }
}
