package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class CmdRosterAdd extends FCommand {

    public CmdRosterAdd() {
        super();

        addAlias("add");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.INVITE)
                .withAction(PermissableAction.ROSTER)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (context.faction.getRoster().size() >= AtlasConfig.getInstance().getMenu().getMaxRosterMembers()) {
            TL.COMMAND_ROSTER_ADD_MAX.send(context.player);
            return;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayer(context.argAsString(0));

        if (player == null) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", context.argAsString(0)));
            return;
        }

        if (context.faction.getRoster().containsKey(player.getUniqueId().toString())) {
            TL.COMMAND_ROSTER_ADD_ALREADYROSTERED.send(context.player);
            return;
        }

        TL.COMMAND_ROSTER_ADD_ADDED.send(context.player, new Refactor("<player>", player.getName()));
        context.faction.getRoster().put(player.getUniqueId().toString(), GameTime.millis());

        Records.getInstance().addRecord(context.faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.INVITATION, FactionRotationAction.RotationGroup.ROSTER));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ROSTER_ADD_DESCRIPTION;
    }
}
