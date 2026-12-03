package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;

public class CmdNear extends FCommand {
    public CmdNear() {
        super();
        addAlias("near");
        addAlias("nearby");

        this.requirements = new CommandRequirements.Builder(Permission.NEAR)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isNearCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        double range = AtlasConfig.getInstance().getFaction().getNearRadius();
        TL.COMMAND_NEAR_USE_MSG.send(context.player);
        for (Entity e : context.player.getNearbyEntities(range, 255, range)) {
            if (e instanceof Player) {
                Player player = (((Player) e).getPlayer());
                FPlayer fplayer = FPlayers.getInstance().getByPlayer(player);
                if (context.faction == fplayer.getFaction()) {
                    double distance = context.player.getLocation().distance(player.getLocation());
                    TL.COMMAND_NEAR_FORMAT.send(context.player, new Refactor("<player>", player.getDisplayName()), new Refactor("<distance>", new DecimalFormat("###,###,###,###.00").format(distance)));
                }
            }

        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_NEAR_DESCRIPTION;
    }
}
