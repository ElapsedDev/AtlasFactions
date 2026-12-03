package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.SpiralTask;
import com.massivecraft.factions.message.TL;

public class CmdBaseRegion extends FCommand {

    public CmdBaseRegion() {
        super();

        addAlias("setbaseregion");
        addAlias("setregion");
        addAlias("shieldregion");

        this.optionalArgs.put("radius", "1");

        this.requirements = new CommandRequirements.Builder(Permission.BASEREGION)
                .withAction(PermissableAction.BASEREGION)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        int chunkRadius = AtlasConfig.getInstance().getFaction().getBaseRegionRadius();
        int radius = context.argAsInt(0, chunkRadius);

        if (radius > chunkRadius || radius <= 0) radius = chunkRadius;

        Region region = new Region();

        new SpiralTask(new FLocation(context.player), radius) {

            @Override
            public boolean work() {

                FLocation fLocation = this.currentFLocation();
                Faction faction = Board.getInstance().getFactionAt(fLocation);

                if (faction.isSystemFaction() || !faction.getId().equals(context.faction.getId())) return true;

                region.addClaim(fLocation);

                return true;
            }

            @Override
            public void onFinish() {

                context.faction.setBaseRegion(region);

                TL.COMMAND_BASELINE_CLAIMED.send(context.player, new Refactor("<amount>", context.faction.getBaseRegion().getClaims().size()));
            }
        };
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_BASEREGION_DESCRIPTION;
    }

}
