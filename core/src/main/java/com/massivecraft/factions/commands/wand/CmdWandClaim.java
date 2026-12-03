package com.massivecraft.factions.commands.wand;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.elapsed.objects.RegionSelection;
import com.massivecraft.factions.listeners.FactionRegionListener;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.util.ArrayList;
import java.util.List;

public class CmdWandClaim extends FCommand {

    public CmdWandClaim() {

        addAlias("claim");

        this.requiredArgs.add("faction");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS).build();
    }

    @Override
    public void perform(CommandContext context) {
        RegionSelection region = FactionRegionListener.getOrCreateSelection(context.player.getUniqueId());

        if (region.getMax() == null || region.getMin() == null) {
            TL.REGION_MISSING_SELECTION.send(context.player);
            return;
        }

        Faction faction = context.argAsFaction(0, Factions.getInstance().getWilderness());

        List<ChunkCoordinates> chunks = getChunks(region);

        for (ChunkCoordinates coordinates : chunks) {
            Board.getInstance().setFactionAt(faction, new FLocation(coordinates.getWorld(), coordinates.getX(), coordinates.getZ()));
        }

        TL.COMMAND_CLAIM_FINISH.send(context.player, new Refactor("<faction>", faction.getTag()), new Refactor("<amount>", chunks.size()));
//        TL.REGION_SELECTION_SET.send(context.player,
//                new Placeholder("<x1>", region.getMax().getX()),
//                new Placeholder("<z1>", region.getMax().getZ()),
//                new Placeholder("<x2>", region.getMin().getX()),
//                new Placeholder("<z2>", region.getMin().getZ()));
    }

    public List<ChunkCoordinates> getChunks(RegionSelection region) {
        int minX = region.getMin().getX();
        int minZ = region.getMin().getZ();
        int maxX = region.getMax().getX();
        int maxZ = region.getMax().getZ();

        String world = region.getMax().getWorld();
        List<ChunkCoordinates> result = new ArrayList<>();

        for (int x = minX; x <= maxX; ++x) {
            for (int z = minZ; z <= maxZ; ++z) {
                result.add(new ChunkCoordinates(x, z, world));
            }
        }

        return result;
    }


    @Override
    public TL getUsageTranslation() {
        return TL.REGION_WAND_CLAIM_DESCRIPTION;
    }
}
