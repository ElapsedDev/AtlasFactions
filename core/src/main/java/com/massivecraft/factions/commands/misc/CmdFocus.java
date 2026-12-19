package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.tasks.TrackerUpdate;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;

public class CmdFocus extends FCommand {

    public CmdFocus() {
        addAlias("focus");

        requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.FOCUS)
                .withAction(PermissableAction.FOCUS)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isFocusCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        FPlayer target = context.argAsFPlayer(0);

        if (target == null) return;

        Player player = target.getPlayer();
        if (player == null || !player.isOnline() || !context.player.canSee(player)
                || EssentialsHook.getInstance().isVanished(player)) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        if (target.getFaction().getId().equalsIgnoreCase(context.faction.getId())) {
            TL.COMMAND_FOCUS_SAMEFACTION.send(context.player);
            return;
        }

        boolean focused = TrackerUpdate.toggleFocus(context.faction, player.getUniqueId(), target.getName());
        TL message = focused ? TL.COMMAND_FOCUS_FOCUSING : TL.COMMAND_FOCUS_NO_LONGER;
        message.send(context.faction, new Refactor("<player>", target.getName()));
    }

    public TL getUsageTranslation() {
        return TL.COMMAND_FOCUS_DESCRIPTION;
    }
}
