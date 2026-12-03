package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.FactionChestMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdChest extends FCommand {

    public CmdChest() {
        addAlias("chest");

        this.optionalArgs.put("faction", "yours");

        this.requirements = new CommandRequirements.Builder(Permission.CHEST)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.CHEST)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        if (context.args.size() == 1 && context.fPlayer.isAdminBypassing()) {

            Faction target = context.argAsFaction(0);

            if (target == null) return;

            new FactionChestMenu(context.player, target).displayMenu();
            return;
        }

        context.player.openInventory(context.faction.getChestInventory());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_DESCRIPTION;
    }
}
