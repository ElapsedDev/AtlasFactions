package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Chunk;
import org.bukkit.Location;

import java.util.List;

public class CmdTntFill extends FCommand {

    public CmdTntFill() {
        super();

        addAlias("fill");

        this.requiredArgs.add("amount");
        this.requiredArgs.add("radius");

        this.requirements = new CommandRequirements.Builder(Permission.TNTFILL)
                .playerOnly()
                .withAction(PermissableAction.TNT_FILL)
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntFillCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        int amount = context.argAsInt(0, 0);

        if (amount <= 0) {
            amount = 1;
        }

        int radius = context.argAsInt(1, 0);
        int maxRadius = AtlasConfig.getInstance().getMenu().getTntFillMaxRadius();

        if (radius <= 0) {
            radius = 1;
        }

        if (radius > maxRadius) {
            radius = maxRadius;
        }

        fillTNT(context.fPlayer, context.player.getLocation(), radius, amount, true);
    }

    public int fillTNT(FPlayer player, Location location, int radius, int amount, boolean fill) {

        TntDispenserTransfer result = TntDispenserTransfer.transfer(player.getFaction(), getChunks(location, radius),
                location, radius, amount, fill, AtlasConfig.getInstance().getMenu().isStrictTntFill());
        TL message = fill ? TL.COMMAND_VAULT_TNT_FILLED : TL.COMMAND_VAULT_TNT_UNFILLED;
        message.send(player, new Refactor("<tnt>", result.getTotal()), new Refactor("<dispenser>", result.getDispensers()));
        return result.getTotal();
    }

    public List<Chunk> getChunks(Location location, int radius) {
        return TntDispenserTransfer.getChunks(location, radius);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_FILL_DESCRIPTION;
    }

}
