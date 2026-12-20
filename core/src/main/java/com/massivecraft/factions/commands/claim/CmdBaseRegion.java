package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.SpiralTask;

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

                TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();
                if (scheduler.isOwnedByCurrentThread(context.player)) {
                    applySelection(context, region);
                } else {
                    scheduler.runForEntity("base-region-selection", context.player, () -> applySelection(context, region));
                }
            }
        };
    }

    private void applySelection(CommandContext original, Region region) {
        if (!original.player.isOnline()) return;

        CommandContext current = new CommandContext(original.player, original.args, original.alias);
        if (current.faction != original.faction || !isEnabled(current)
                || !requirements.computeRequirements(current, false)) return;

        current.faction.setBaseRegion(region);
        TL.COMMAND_BASELINE_CLAIMED.send(current.player,
                new Refactor("<amount>", current.faction.getBaseRegion().getClaims().size()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_BASEREGION_DESCRIPTION;
    }

}
