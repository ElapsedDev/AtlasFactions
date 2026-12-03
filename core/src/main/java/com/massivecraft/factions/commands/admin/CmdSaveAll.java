package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdSaveAll extends FCommand {

    public CmdSaveAll() {
        super();
        addAlias("saveall");
        addAlias("save");

        this.requirements = new CommandRequirements.Builder(Permission.SAVE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        FPlayers.getInstance().save(false);
        Factions.getInstance().save(false);
        Board.getInstance().save(false);
        Conf.save();
        TL.COMMAND_SAVEALL_SUCCESS.send(context.sender);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SAVEALL_DESCRIPTION;
    }

}
