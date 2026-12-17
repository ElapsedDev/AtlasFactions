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
import com.massivecraft.factions.util.Times;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class CmdRosterRemove extends FCommand {

    public CmdRosterRemove() {
        super();

        addAlias("remove");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.ROSTER)
                .withAction(PermissableAction.ROSTER)
                .memberOnly()
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        OfflinePlayer player = Bukkit.getOfflinePlayer(context.argAsString(0));

        if (player.getUniqueId().equals(context.player.getUniqueId())) {
            TL.COMMAND_ROSTER_REMOVE_SELFKICK.send(context.player);
            return;
        }

        if (!AtlasConfig.getInstance().getFaction().isGrace() && !context.faction.canRosterKick()) {
            long timeleft = AtlasConfig.getInstance().getMenu().getRosterRotationCooldown()
                    - (GameTime.millis() - context.faction.getLastRosterKick());
            TL.COMMAND_ROSTER_REMOVE_COOLDOWN.send(context.player, new Refactor("<time>", Times.getDurationBreakdown(timeleft)));
            return;
        }

        if (!player.hasPlayedBefore()) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", context.argAsString(0)));
            return;
        }

        if (!context.faction.getRoster().containsKey(player.getUniqueId().toString())) {
            TL.COMMAND_ROSTER_REMOVE_NOEXIST.send(context.player);
            return;
        }

        if (!AtlasConfig.getInstance().getFaction().isGrace()) {
            context.faction.setLastRosterKick(GameTime.millis());
        }

        TL.COMMAND_ROSTER_REMOVE_REMOVED.send(context.player, new Refactor("<player>", player.getName()));
        context.faction.getRoster().remove(player.getUniqueId().toString());
        Records.getInstance().addRecord(context.faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.KICK, FactionRotationAction.RotationGroup.ROSTER));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ROSTER_REMOVE_DESCRIPTION;
    }
}
