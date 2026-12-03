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

        if (target == null) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        // If someone is vanished
        if (EssentialsHook.getInstance().isVanished(target.getPlayer())) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        if (target.getFaction().getId().equalsIgnoreCase(context.faction.getId())) {
            TL.COMMAND_FOCUS_SAMEFACTION.send(context.player);
            return;
        }

        if ((context.faction.getFocused() != null) && (context.faction.getFocused().equalsIgnoreCase(target.getName()))) {
            context.faction.setFocused(null);
            TrackerUpdate.unfocus(context.faction.getId());
            TL.COMMAND_FOCUS_NO_LONGER.send(context.faction, new Refactor("<player>", target.getName()));
            return;
        }

        TL.COMMAND_FOCUS_FOCUSING.send(context.faction, new Refactor("<player>", target.getName()));
        context.faction.setFocused(target.getName());
        TrackerUpdate.focus(context.faction.getId(), target.getPlayer().getUniqueId());
    }

    public TL getUsageTranslation() {
        return TL.COMMAND_FOCUS_DESCRIPTION;
    }
}
