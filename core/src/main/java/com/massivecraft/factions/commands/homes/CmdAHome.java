package com.massivecraft.factions.commands.homes;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.event.player.PlayerTeleportEvent;

public class CmdAHome extends FCommand {

    public CmdAHome() {
        super();
        addAlias("ahome");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.AHOME).memberOnly().noDisableOnLock().build();
    }


    @Override
    public void perform(CommandContext context) {
        FPlayer target = context.argAsBestFPlayerMatch(0);
        if (target == null) {
            TL.GENERIC_NOPLAYERMATCH.send(context.player, new Refactor("<player>", context.argAsString(0)));
            return;
        }

        if (target.isOnline()) {
            Faction faction = target.getFaction();
            if (faction.hasHome()) {
                target.getPlayer().teleport(faction.getHome(), PlayerTeleportEvent.TeleportCause.PLUGIN);
                TL.COMMAND_AHOME_SUCCESS.send(context.player, new Refactor("<player>", target.getName()));
                TL.COMMAND_AHOME_TARGET.send(target);
            } else {
                TL.COMMAND_AHOME_NOHOME.send(context.player, new Refactor("<player>", target.getName()));
            }
        } else {
            TL.COMMAND_AHOME_OFFLINE.send(context.player, new Refactor("<player>", target.getName()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_AHOME_DESCRIPTION;
    }
}
