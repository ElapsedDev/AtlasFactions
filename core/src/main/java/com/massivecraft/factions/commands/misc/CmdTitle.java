package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.TextUtil;

public class CmdTitle extends FCommand {

    public CmdTitle() {
        addAlias("title");
        this.requiredArgs.add("player name");
        this.optionalArgs.put("title", "");

        this.requirements = new CommandRequirements.Builder(Permission.TITLE)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer you = context.argAsBestFPlayerMatch(0);

        if (you == null) return;

        context.args.remove(0);
        String title = TextUtil.implode(context.args, " ");

        if (!context.canIAdministerYou(context.fPlayer, you)) return;
        // if economy is enabled, they're not on the bypass list, and this command has a cost set, make 'em pay
        you.setTitle(context.sender, title);
        // Inform
        TL.COMMAND_TITLE_CHANGED.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)), new Refactor("<victim>", you.describeTo(context.faction, true)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_TITLE_DESCRIPTION;
    }

}
