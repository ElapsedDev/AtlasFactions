package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Location;

public class CmdCoords extends FCommand {

    public CmdCoords() {
        super();
        addAlias("coords");
        addAlias("coord");

        this.requirements = new CommandRequirements.Builder(Permission.COORD)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isSelfCoordsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Location location = context.player.getLocation();
        for (FPlayer fPlayer : context.faction.getFPlayersWhereOnline(true)) {

            TL.COMMAND_COORDS_MESSAGE.send(fPlayer,
                    new Refactor("<player>", context.player.getName()),
                    new Refactor("<x>", location.getBlockX()),
                    new Refactor("<y>", location.getBlockY()),
                    new Refactor("<z>", location.getBlockZ()),
                    new Refactor("<world>", location.getWorld().getName()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_COORDS_DESCRIPTION;
    }


}
