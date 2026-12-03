package com.massivecraft.factions.commands.strikes;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.StrikeMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdStrikesInfo extends FCommand {

    public CmdStrikesInfo() {
        super();

        addAlias("info");

        this.optionalArgs.put("<faction>", "your");

        this.requirements = new CommandRequirements.Builder(Permission.STRIKES)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (context.args.size() >= 1 && (context.fPlayer.isAdminBypassing() || context.player.isOp())) {
            Faction target = context.argAsFaction(0, context.faction);

            if (target.getStrikes().size() <= 0){
                TL.COMMAND_STRIKES_NONE.send(context.player, new Refactor("<faction>", target.getTag()));
                return;
            }

            new StrikeMenu(context.player, target).displayMenu();
            return;
        }

        if (context.faction.getStrikes().size() <= 0){
            TL.COMMAND_STRIKES_NONE.send(context.player, new Refactor("<faction>", context.faction.getTag()));
            return;
        }

        new StrikeMenu(context.player, context.faction).displayMenu();
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_STRIKES_INFO_DESCRIPTION;
    }


}
