package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.message.TL;

public class CmdInviteList extends CmdShowInvites {

    public CmdInviteList() {
        super("list");
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INVITE_LIST_DESCRIPTION;
    }
}
