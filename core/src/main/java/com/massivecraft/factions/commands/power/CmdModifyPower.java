package com.massivecraft.factions.commands.power;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdModifyPower extends FCommand {

    public CmdModifyPower() {
        super();

        addAlias("pm");
        addAlias("mp");
        addAlias("modifypower");
        addAlias("modpower");

        this.requiredArgs.add("name");
        this.requiredArgs.add("power");

        this.requirements = new CommandRequirements.Builder(Permission.MODIFY_POWER)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        // /f modify <name> #
        FPlayer player = context.argAsBestFPlayerMatch(0);
        Double number = context.argAsDouble(1); // returns null if not a Double.

        if (player == null || number == null) {
            context.sender.sendMessage(getHelpShort());
            return;
        }

        player.alterPower(number);
        int newPower = player.getPowerRounded(); // int so we don't have super long doubles.
        TL.COMMAND_POWER_MODIFY_ADDED.send(context.player,
                new Refactor("<value>", number),
                new Refactor("<player>", player.getName()),
                new Refactor("<power>", newPower));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_POWER_MODIFY_DESCRIPTION;
    }
}
