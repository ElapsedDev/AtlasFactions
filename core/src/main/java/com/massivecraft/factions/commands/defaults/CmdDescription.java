package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.TextUtil;

public class CmdDescription extends FCommand {

    public CmdDescription() {
        super();
        addAlias("desc");
        addAlias("description");

        this.requiredArgs.add("desc");

        this.requirements = new CommandRequirements.Builder(Permission.DESCRIPTION)
                .withAction(PermissableAction.DESCRIPTION)
                .playerOnly()
                .memberOnly()
                .noErrorOnManyArgs()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        // since "&" color tags seem to work even through plain old FPlayer.sendMessage() for some reason, we need to break those up
        // And replace all the % because it messes with string formatting and this is easy way around that.
        context.faction.setDescription(TextUtil.implode(context.args, " ").replaceAll("%", "").replaceAll("(&([a-f0-9klmnor]))", "& $2"));

        if (!Conf.broadcastDescriptionChanges) {
            TL.COMMAND_DESCRIPTION_CHANGED.send(context.player, new Refactor("<faction>", context.faction.describeTo(context.fPlayer)));
            TL.message(context.player, context.faction.getDescription());
            return;
        }

        // Broadcast the description to everyone
        for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
            TL.COMMAND_DESCRIPTION_CHANGES.send(fplayer, new Refactor("<faction>", context.faction.describeTo(fplayer)));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DESCRIPTION_DESCRIPTION;
    }

}
