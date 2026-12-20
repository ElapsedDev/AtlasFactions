package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.message.TL;

import java.util.ArrayList;

public class CmdAutoHelp extends FCommand {

    public CmdAutoHelp() {
        addAlias("?");
        addAlias("h");
        addAlias("help");

        this.setHelpShort("");

        this.optionalArgs.put("page", "1");
    }

    @Override
    public void perform(CommandContext context) {

        if (context.commandChain.isEmpty()) return;

        FCommand pcmd = context.commandChain.get(context.commandChain.size() - 1);

        ArrayList<String> lines = new ArrayList<>(pcmd.helpLong);

        for (FCommand scmd : pcmd.subCommands) {
            if (scmd.isFeatureEnabled() && scmd.visibility == CommandVisibility.VISIBLE
                    && scmd.requirements.computeRequirements(context, false)) {
                lines.add(scmd.getUseageTemplate(context, true));
            }
            // TODO deal with other visibilities
        }

        TL.message(context.player, FactionsPlugin.getInstance().getTextUtil().getPage(lines, context.argAsInt(0, 1), TL.COMMAND_HELP_HELPFOR.toString() + pcmd.getAliases().get(0) + "\""));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_HELP_DESCRIPTION;
    }
}
