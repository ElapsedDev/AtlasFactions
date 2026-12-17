package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionInviteAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdDeinvite extends FCommand {

    public CmdDeinvite() {
        super();
        addAlias("deinvite");
        addAlias("deinv");

        this.optionalArgs.put("player name", "name");

        this.requirements = new CommandRequirements.Builder(Permission.DEINVITE)
                .withAction(PermissableAction.INVITE)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer you = context.argIsSet(0) ? context.argAsBestFPlayerMatch(0) : null;
        if (you == null) {
            CmdShowInvites.sendInvites(context, TL.COMMAND_DEINVITE_CANDEINVITE, TL.COMMAND_DEINVITE_CLICKTODEINVITE);
            return;
        }

        if (you.getFaction() == context.faction) {
            TL.COMMAND_DEINVITE_ALREADYMEMBER.send(context.player, new Refactor("<player>", you.getName()), new Refactor("<faction>", context.faction.getTag()));
            TL.COMMAND_DEINVITE_MIGHTWANT.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
            return;
        }

        Records.getInstance().addRecord(context.faction, FactionAction.INVITE, new FactionInviteAction(context.player, you.getPlayer(), false, false));

        context.faction.deinvite(you);

        TL.COMMAND_DEINVITE_REVOKED.send(you, new Refactor("<player>", context.fPlayer.describeTo(you)), new Refactor("<faction>", context.faction.describeTo(you)));
        TL.COMMAND_DEINVITE_REVOKES.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction)), new Refactor("<victim>", you.describeTo(context.faction)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DEINVITE_DESCRIPTION;
    }

}
