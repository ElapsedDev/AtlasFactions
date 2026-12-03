package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionClaimAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;

public class CmdClaimLine extends FCommand {

    public static final BlockFace[] axis = {BlockFace.SOUTH, BlockFace.WEST, BlockFace.NORTH, BlockFace.EAST};

    public CmdClaimLine() {

        // Aliases
        addAlias("claimline");
        addAlias("cl");

        // Args
        this.optionalArgs.put("amount", "1");
        this.optionalArgs.put("direction", "facing");
        this.optionalArgs.put("faction", "you");

        this.requirements = new CommandRequirements.Builder(Permission.CLAIM_LINE)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.CLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        // Args
        int amount = context.argAsInt(0, 1); // Default to 1

        if (amount < 1) {
            TL.COMMAND_CLAIM_INVALIDRADIUS.send(context.player);
            return;
        }
        if (amount > Conf.lineClaimLimit) {
            TL.COMMAND_CLAIM_LINE_ABOVEMAX.send(context.player, new Refactor("<value>", Conf.lineClaimLimit));
            return;
        }

        String direction = context.argAsString(1);
        BlockFace blockFace;

        if (direction == null) {
            blockFace = axis[Math.round(context.player.getLocation().getYaw() / 90f) & 0x3];
        } else if (direction.equalsIgnoreCase("north")) {
            blockFace = BlockFace.NORTH;
        } else if (direction.equalsIgnoreCase("east")) {
            blockFace = BlockFace.EAST;
        } else if (direction.equalsIgnoreCase("south")) {
            blockFace = BlockFace.SOUTH;
        } else if (direction.equalsIgnoreCase("west")) {
            blockFace = BlockFace.WEST;
        } else {
            TL.COMMAND_CLAIM_LINE_NOTVALID.send(context.player, new Refactor("<direction>", direction));
            return;
        }

        final Faction forFaction = (context.fPlayer.isAdminBypassing() || context.player.isOp()) ? context.argAsFaction(2, context.faction) : context.fPlayer.getFaction();

        Location location = context.player.getLocation();

        // TODO: make this a task like claiming a radius?
        for (int i = 0; i < amount; i++) {
            boolean success = context.fPlayer.attemptClaim(forFaction, location, true);

            if (success && !forFaction.isSystemFaction()) {
                Records.getInstance().addRecord(forFaction, FactionAction.CLAIM, new FactionClaimAction(context.player, true, new FLocation(location)));
            }

            location = location.add(blockFace.getModX() * 16, 0, blockFace.getModZ() * 16);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CLAIM_LINE_DESCRIPTION;
    }
}
