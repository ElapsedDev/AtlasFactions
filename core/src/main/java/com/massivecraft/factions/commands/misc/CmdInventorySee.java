package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.InventorySeeMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CmdInventorySee extends FCommand {

    public CmdInventorySee() {
        super();

        addAlias("invsee");
        addAlias("inventory");

        this.requiredArgs.add("player");


        this.requirements = new CommandRequirements.Builder(Permission.INVENTORY_SEE)
                .withAction(PermissableAction.INVENTORY_SEE)
                .memberOnly()
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        Player player = Bukkit.getPlayer(context.argAsString(0));

        if (player == null) {
            TL.COMMAND_INVENTORYSEE_PLAYEROFFLINE.send(context.player);
            return;
        }

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        if (!fPlayer.getFaction().getId().equals(context.faction.getId())) {
            TL.COMMAND_INVENTORYSEE_NOTSAMEFACTION.send(context.player);
            return;
        }

        new InventorySeeMenu(context.player, player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INVENTORYSEE_DESCRIPTION;
    }
}
