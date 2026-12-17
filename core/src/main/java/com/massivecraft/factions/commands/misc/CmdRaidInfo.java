package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.RaidTimer;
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

        if (faction == null) return;
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        long now = GameTime.millis();
        long grace = settings.getCooldown() - (now - faction.getPreviousRaid());
        Faction attacker = faction.getRaider();
        Faction defender = faction.getRaiding();
        boolean defending = RaidTimer.forPair(settings, attacker, faction, now).isPresent();
        boolean attacking = RaidTimer.forPair(settings, faction, defender, now).isPresent();

        TL.message(context.player, AtlasConfig.getInstance().getFaction().getFactionRaidStatus(),
                new Refactor("<raiding>", attacking ? defender.getTag() : "N/A"),
                new Refactor("<raider>", defending ? attacker.getTag() : "N/A"),
                new Refactor("<grace>", grace > 0 ? Times.getDurationBreakdown(grace) : "Disabled"));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAIDINFO_DESCRIPTION;
    }
}
