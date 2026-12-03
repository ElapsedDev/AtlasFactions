package com.massivecraft.factions.commands.roles;

public class CmdPromote extends FPromoteCommand {

    public CmdPromote() {
        addAlias("promote");
        addAlias("promo");
        this.relative = 1;
    }
}
