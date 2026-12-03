package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.FactionShop;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdShop extends FCommand {

    public CmdShop() {
        addAlias("shop");

        this.requirements = new CommandRequirements.Builder(Permission.SHOP)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isFactionShopCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new FactionShop(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHOP_DESCRIPTION;
    }
}
