package com.massivecraft.factions.commands.warps;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdSetFWarp extends FCommand {

    public CmdSetFWarp() {
        super();

        addAlias("setwarp");
        addAlias("sw");
        this.requiredArgs.add("warp");
        this.optionalArgs.put("password", "password");

        this.requirements = new CommandRequirements.Builder(Permission.SETWARP)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.SETWARP)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isWarpCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (!(context.fPlayer.getRelationToLocation() == Relation.MEMBER)) {
            TL.COMMAND_SETFWARP_NOTCLAIMED.send(context.player);
            return;
        }

        String warp = context.argAsString(0);
        String password = context.argAsString(1);
        FactionWarp data = new FactionWarp(warp, context.player.getLocation(), password != null ? password : "",
                ItemLibrary.getInstance().create(ItemIcons.WARP_DEFAULT));

        int limit;
        boolean allowed;
        synchronized (context.faction) {
            limit = context.faction.getUpgrade(UpgradeType.WARPS).getExpansion();
            int count = context.faction.getWarps().size();
            // A lost perk preserves travel and deletion, but excess destinations cannot be repurposed.
            allowed = count < limit || (count == limit && context.faction.isWarp(warp));
            if (allowed) context.faction.setWarp(warp, data);
        }
        if (!allowed) {
            TL.COMMAND_SETFWARP_LIMIT.send(context.player, new Refactor("<max>", limit));
            return;
        }

        TL.COMMAND_SETFWARP_SET.send(context.player, new Refactor("<warp>", warp), new Refactor("<password>", password != null ? password : ""));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SETFWARP_DESCRIPTION;
    }
}
