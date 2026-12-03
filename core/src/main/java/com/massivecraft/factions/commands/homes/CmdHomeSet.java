package com.massivecraft.factions.commands.homes;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdHomeSet extends FCommand {

    public CmdHomeSet() {
        addAlias("sethome");
        this.optionalArgs.put("faction tag", "mine");

        this.requirements = new CommandRequirements.Builder(Permission.SETHOME)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.SETHOME)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isFactionHomesCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.argAsFaction(0, context.faction);
        if (faction == null) {
            return;
        }

        // Can the player set the faction home HERE?
        if (!Permission.BYPASS.has(context.player) &&
                Conf.homesMustBeInClaimedTerritory &&
                Board.getInstance().getFactionAt(new FLocation(context.player)) != faction) {
            TL.COMMAND_SETHOME_NOTCLAIMED.send(context.player);
            return;
        }

        faction.setHome(context.player.getLocation());

        TL.COMMAND_SETHOME_SET.send(faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)));
        TL.message(faction, FCommand.getInstance().getUseageTemplate(context));
        if (faction != context.faction) {
            TL.COMMAND_SETHOME_SETOTHER.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SETHOME_DESCRIPTION;
    }

}
