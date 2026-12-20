package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

public class CmdAltJoin extends FCommand {

    public CmdAltJoin() {
        super();

        addAlias("join");

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .playerOnly()
                .build();

        this.requiredArgs.add("faction");
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (context.fPlayer.hasFaction()) {
            TL.COMMAND_CREATE_MUSTLEAVE.send(context.player);
            return;
        }

        Faction faction = context.argAsFaction(0);

        if (faction == null) return;

        if (!faction.isAltOpen() && !faction.altInvited(context.fPlayer)) {
            TL.COMMAND_ALT_JOIN_NOTOPEN.send(context.player);
            return;
        }

        int altLimit = faction.getUpgrade(UpgradeType.ALTS).getExpansion();

        if (altLimit > 0 && faction.getAltPlayers().size() >= altLimit) {
            TL.COMMAND_JOIN_ATLIMIT.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)), new Refactor("<limit>", altLimit), new Refactor("<player>", context.fPlayer.describeTo(context.fPlayer, false)));
            return;
        }

        // Check for ban
        if (!context.fPlayer.isAdminBypassing() && faction.isBanned(context.fPlayer)) {
            TL.COMMAND_JOIN_BANNED.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)));
            return;
        }

        // trigger the join event (cancellable)
        FPlayerJoinEvent joinEvent = new FPlayerJoinEvent(context.fPlayer, faction, FPlayerJoinEvent.PlayerJoinReason.COMMAND);
        Bukkit.getServer().getPluginManager().callEvent(joinEvent);

        if (joinEvent.isCancelled() || !AtlasConfig.getInstance().getFaction().isAltCommand()) return;

        // Join listeners can revoke the invitation or fill the last alt slot.
        altLimit = faction.getUpgrade(UpgradeType.ALTS).getExpansion();
        if (context.fPlayer.hasFaction() || !requirements.computeRequirements(context, false)
                || (!faction.isAltOpen() && !faction.altInvited(context.fPlayer))
                || (!context.fPlayer.isAdminBypassing() && faction.isBanned(context.fPlayer))
                || (altLimit > 0 && faction.getAltPlayers().size() >= altLimit)) return;

        TL.COMMAND_JOIN_JOINED.send(faction, new Refactor("<player>", context.fPlayer.describeTo(faction, true)));

        context.fPlayer.resetFactionData();

        context.fPlayer.setFaction(faction, true);
        MemoryFPlayer.assignInitialRole(context.fPlayer, faction.getDefaultRole());
        faction.deinvite(context.fPlayer);
        Records.getInstance().addRecord(faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.INVITATION, FactionRotationAction.RotationGroup.ALT));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_CLOSE_DESCRIPTION;
    }

}
