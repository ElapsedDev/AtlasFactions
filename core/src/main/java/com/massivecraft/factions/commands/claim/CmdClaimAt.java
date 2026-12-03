package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionClaimAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdClaimAt extends FCommand {

    public CmdClaimAt() {
        super();
        addAlias("claimat");

        this.requiredArgs.add("world");
        this.requiredArgs.add("x");
        this.requiredArgs.add("z");

        this.optionalArgs.put("<update>", "true");

        this.requirements = new CommandRequirements.Builder(Permission.CLAIMAT)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.CLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        Integer x = context.argAsInt(1);
        Integer z = context.argAsInt(2);
        FLocation center = new FLocation(context.player);
        if (x == null || z == null || !center.getWorldName().equals(context.argAsString(0))
                || !withinMap(center, x, z, Conf.mapWidth, context.fPlayer.getMapHeight(), Conf.showMapFactionKey)) {
            TL.COMMAND_CLAIM_DENIED.send(context.player);
            return;
        }

        FLocation target = new FLocation(center.getWorldName(), x, z);
        if (!context.fPlayer.attemptClaim(context.faction, target, true)) return;

        Records.getInstance().addRecord(context.faction, FactionAction.CLAIM, new FactionClaimAction(context.player, true, target));
        if (Boolean.parseBoolean(context.argAsString(3, "false"))) {
            context.player.performCommand("f map");
        }
    }

    static boolean withinMap(FLocation center, int x, int z, int width, int height, boolean showKey) {
        long dx = x - center.getX();
        long dz = z - center.getZ();
        return width > 0 && height > 0 && Math.abs(dx) <= width / 2
                && dz >= -(height / 2) && dz <= height / 2 - (showKey ? 1 : 0);
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CLAIM_AT_DESCRIPTION;
    }
}
