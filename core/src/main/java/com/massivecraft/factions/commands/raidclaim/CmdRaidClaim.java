package com.massivecraft.factions.commands.raidclaim;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.RaidClaimPanelMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

/**
 * Created by Peyton on 3/2/2021 7:55 PM.
 */
public class CmdRaidClaim extends FCommand {

    public CmdRaidClaim() {
        super();

        addAlias("raidclaim");
        addAlias("raidclaims");
        addAlias("rclaims");
        addAlias("rc");

        this.requirements = new CommandRequirements.Builder(Permission.RAID_CLAIM)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.RAID_CLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isRaidClaimsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new RaidClaimPanelMenu(context.player).displayMenu();
        TL.COMMAND_RAID_CLAIM_MENU_OPEN.send(context.player);

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAID_CLAIM_DESCRIPTION;
    }
}
