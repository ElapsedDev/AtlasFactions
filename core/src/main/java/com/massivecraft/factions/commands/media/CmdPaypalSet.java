package com.massivecraft.factions.commands.media;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPaypalSet extends FCommand {

    public CmdPaypalSet() {
        addAlias("setpaypal");
        this.requiredArgs.add("email");

        this.requirements = new CommandRequirements.Builder(Permission.PAYPALSET)
                .withAction(PermissableAction.PAYPAL_SET)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPaypalCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        String paypal = context.argAsString(0);

        if (paypal == null) return;

        context.faction.setPaypal(paypal);
        TL.COMMAND_MEDIA_PAYPAL_SET_SUCCESSFUL.send(context.player, new Refactor("<paypal>", paypal));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MEDIA_PAYPAL_SET_DESCRIPTION;
    }
}
