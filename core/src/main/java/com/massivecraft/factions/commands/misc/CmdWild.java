package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.WorldBorder;

import java.util.concurrent.ThreadLocalRandom;

public class CmdWild extends FCommand {

    public CmdWild() {
        super();

        addAlias("wild");

        this.requirements = new CommandRequirements.Builder(Permission.WILD_TELEPORT)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        Location location = context.player.getLocation();

        WorldBorder worldBorder = location.getWorld().getWorldBorder();

        int maxX = (int) (worldBorder.getSize() / 2);
        int maxZ = (int) (worldBorder.getSize() / 2);
        int minX = (int) (-worldBorder.getSize() / 2);
        int minZ = (int) (-worldBorder.getSize() / 2);

        for (int i = 0; i < 3; i++) {

            int x = ThreadLocalRandom.current().nextInt(minX, maxX) >> 4;
            int z = ThreadLocalRandom.current().nextInt(minZ, maxZ) >> 4;

            FLocation flocation = new FLocation(location.getWorld().getName(), x, z);
            Faction faction = Board.getInstance().getFactionAt(flocation);

            if (faction.isWilderness()) {

                Chunk chunk = location.getWorld().getChunkAt(x, z);

                if (!chunk.isLoaded()) {
                    chunk.load();
                }

                Location block = chunk.getBlock(7, 0, 7).getLocation();
                int y = chunk.getWorld().getHighestBlockYAt(block);

                Location destination = chunk.getBlock(7, y + 1, 7).getLocation();
                if (!EssentialsHook.getInstance().handleTeleport(context.player, destination)) {
                    context.player.teleport(destination);
                }
                TL.WILD_TELEPORT_TELEPORTED.send(context.player);
                return;
            }
        }

        TL.WILD_TELEPORT_FAILED.send(context.player);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.WILD_TELEPORT_DESCRIPTION;
    }
}
