package com.massivecraft.factions.commands.roles;

public class CmdDemote extends FPromoteCommand {

    public CmdDemote() {
        addAlias("demote");
        this.relative = -1;
    }
}
