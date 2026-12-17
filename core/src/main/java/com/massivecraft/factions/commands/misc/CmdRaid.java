package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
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

import java.util.Optional;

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

        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        long now = GameTime.millis();
        if (context.fPlayer.isAdminBypassing()) {
            for (Faction faction : Factions.getInstance().getAllFactions()) {
                showRaid(context, faction, settings, now);
            }
        } else if (!showRaid(context, context.faction, settings, now)) {
            TL.COMMAND_RAID_EMPTY.send(context.player);
        }
    }

    private boolean showRaid(CommandContext context, Faction faction, RaidSettings settings, long now) {
        Faction defender = faction.getRaiding();
        Optional<RaidTimer> timer = RaidTimer.forPair(settings, faction, defender, now);
        if (!timer.isPresent()) return false;

        TL.message(context.player, settings.getInfoMessages(),
                new Refactor("<phase>", timer.get().getPhase().getName()),
                new Refactor("<victim>", defender.getTag()),
                new Refactor("<time>", Times.getDurationBreakdown(timer.get().getRemainingMillis())));
        return true;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAID_DESCRIPTION;
    }
}
