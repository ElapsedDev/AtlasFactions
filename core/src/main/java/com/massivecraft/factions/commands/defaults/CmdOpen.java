package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdOpen extends FCommand {

    public CmdOpen() {
        super();
        addAlias("open");
        this.optionalArgs.put("yes/no", "flip");

        this.requirements = new CommandRequirements.Builder(Permission.OPEN)
                .withAction(PermissableAction.OPEN)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        context.faction.setOpen(context.argAsBool(0, !context.faction.getOpen()));

        String open = context.faction.getOpen() ? TL.COMMAND_OPEN_OPEN.toString() : TL.COMMAND_OPEN_CLOSED.toString();

        if (AtlasConfig.getInstance().getFaction().isBroadcastOpen()) {
            for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
                if (fplayer.getFactionId().equals(context.faction.getId())) {
                    TL.COMMAND_OPEN_CHANGES.send(fplayer, new Refactor("<player>", context.fPlayer.getName()), new Refactor("<status>", open));
                    continue;
                }
                TL.COMMAND_OPEN_CHANGED.send(fplayer, new Refactor("<faction>", context.faction.getTag(fplayer.getFaction())), new Refactor("<status>", open));
            }
        } else {
            TL.COMMAND_OPEN_CHANGES.send(context.faction, new Refactor("<player>", context.fPlayer.getName()), new Refactor("<status>", open));
        }

        // Inform

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_OPEN_DESCRIPTION;
    }

}
