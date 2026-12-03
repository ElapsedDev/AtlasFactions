package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.World;

public class CmdSafeunclaimall extends FCommand {

    public CmdSafeunclaimall() {
        addAlias("safeunclaimall");
        addAlias("safedeclaimall");
        this.optionalArgs.put("world", "all");

        this.requirements = new CommandRequirements.Builder(Permission.MANAGE_SAFE_ZONE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        String worldName = context.argAsString(0);
        World world = null;

        if (worldName != null) {
            world = Bukkit.getWorld(worldName);
        }

        String id = Factions.getInstance().getSafeZone().getId();

        if (world == null) {
            Board.getInstance().unclaimAll(id);
        } else {
            Board.getInstance().unclaimAllInWorld(id, world);
        }

        TL.COMMAND_SAFEUNCLAIMALL_UNCLAIMED.send(context.player);

        if (Conf.logLandUnclaims) {
            TL.COMMAND_SAFEUNCLAIMALL_UNCLAIMEDLOG.send(context.player, new Refactor("<player>", context.sender.getName()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SAFEUNCLAIMALL_DESCRIPTION;
    }

}
