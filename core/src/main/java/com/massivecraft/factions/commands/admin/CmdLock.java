package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdLock extends FCommand {


    public CmdLock() {
        super();
        addAlias("lock");
        this.optionalArgs.put("on/off", "flip");

        this.requirements = new CommandRequirements.Builder(Permission.LOCK)
                .noDisableOnLock()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FactionsPlugin.getInstance().setLocked(context.argAsBool(0, !FactionsPlugin.getInstance().isLocked()));

        if (FactionsPlugin.getInstance().isLocked()) {
            TL.COMMAND_LOCK_LOCKED.send(context.player);
        } else {
            TL.COMMAND_LOCK_UNLOCKED.send(context.player);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_LOCK_DESCRIPTION;
    }

}
