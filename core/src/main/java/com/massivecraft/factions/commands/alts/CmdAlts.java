package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdAlts extends FCommand {

    public CmdAltClose cmdAltClose = new CmdAltClose();
    public CmdAltOpen cmdAltOpen = new CmdAltOpen();
    public CmdAltJoin cmdAltJoin = new CmdAltJoin();
    public CmdAltKick cmdAltKick = new CmdAltKick();
    /** @deprecated Use {@link #cmdAltList}. */
    @Deprecated
    public CmdAltInviteList cmdAltInviteList = new CmdAltInviteList();
    public CmdAltList cmdAltList = cmdAltInviteList;
    public CmdAltInvite cmdAltInvite = new CmdAltInvite();
    public CmdAltRevoke cmdAltRevoke = new CmdAltRevoke();

    public CmdAlts(){
        super();

        addAlias("alt");
        addAlias("alts");

        this.addSubCommand(cmdAltClose);
        this.addSubCommand(cmdAltOpen);
        this.addSubCommand(cmdAltJoin);
        this.addSubCommand(cmdAltKick);
        this.addSubCommand(cmdAltList);
        this.addSubCommand(cmdAltInvite);
        this.addSubCommand(cmdAltRevoke);

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        context.commandChain.add(this);
        FCommand.getInstance().getCmdAutoHelp().execute(context);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALTS_DESCRIPTION;
    }

}
