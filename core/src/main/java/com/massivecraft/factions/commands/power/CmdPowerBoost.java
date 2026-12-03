package com.massivecraft.factions.commands.power;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.command.ConsoleCommandSender;

import java.util.logging.Level;

public class CmdPowerBoost extends FCommand {

    public CmdPowerBoost() {
        super();
        addAlias("powerboost");
        this.requiredArgs.add("plugin|f|player|faction");
        this.requiredArgs.add("name");
        this.requiredArgs.add("# or reset");

        this.requirements = new CommandRequirements.Builder(Permission.POWERBOOST)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        String type = context.argAsString(0).toLowerCase();
        boolean doPlayer = true;
        if (type.equals("f") || type.equals("faction")) {
            doPlayer = false;
        } else if (!type.equals("plugin") && !type.equals("player")) {
            TL.COMMAND_POWER_BOOST_HELP_1.send(context.player);
            TL.COMMAND_POWER_BOOST_HELP_2.send(context.player);
            return;
        }

        Double targetPower = context.argAsDouble(2);
        if (targetPower == null) {
            if (context.argAsString(2).equalsIgnoreCase("reset")) {
                targetPower = 0D;
            } else {
                TL.COMMAND_POWER_BOOST_INVALIDNUM.send(context.player);
                return;
            }
        }

        String target;

        if (doPlayer) {
            FPlayer targetPlayer = context.argAsBestFPlayerMatch(1);
            if (targetPlayer == null) {
                return;
            }

            if (targetPower != 0) {
                targetPower += targetPlayer.getPowerBoost();
            }
            targetPlayer.setPowerBoost(targetPower);
            target = TL.COMMAND_POWER_BOOST_PLAYER.toString(new Refactor("<player>", targetPlayer.getName()));
        } else {
            Faction targetFaction = context.argAsFaction(1);
            if (targetFaction == null) {
                return;
            }

            if (targetPower != 0) {
                targetPower += targetFaction.getPowerBoost();
            }
            targetFaction.setPowerBoost(targetPower);
            target = TL.COMMAND_POWER_BOOST_FACTION.toString(new Refactor("<faction>", targetFaction.getTag()));
        }

        int roundedPower = (int) Math.round(targetPower);
        TL.COMMAND_POWER_BOOST_BOOST.send(context.player, new Refactor("<player>", target), new Refactor("<power>", roundedPower));
        if (!(context.sender instanceof ConsoleCommandSender)) {
            TL.print(Level.INFO, TL.COMMAND_POWER_BOOST_BOOSTLOG.toString(), new Refactor("<player>", context.fPlayer.getName()), new Refactor("<target>", target), new Refactor("<power>", roundedPower));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_POWER_BOOST_DESCRIPTION;
    }
}
