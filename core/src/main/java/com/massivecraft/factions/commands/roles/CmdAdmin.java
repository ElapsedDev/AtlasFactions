package com.massivecraft.factions.commands.roles;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRoleAction;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

public class CmdAdmin extends FCommand {

    public CmdAdmin() {
        super();
        addAlias("admin");
        addAlias("setadmin");
        addAlias("leader");
        addAlias("setleader");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.ADMIN).withRole(Role.LEADER).build();
    }

    @Override
    public void perform(CommandContext context) {


        FPlayer target = context.argAsBestFPlayerMatch(0);

        if (target == null) {
            return;
        }

        boolean permAny = Permission.ADMIN_ANY.has(context.sender, false);
        Faction targetFaction = target.getFaction();

        if (targetFaction != context.faction && !permAny) {
            TL.COMMAND_ADMIN_NOTMEMBER.send(context.player, new Refactor("<player>", target.describeTo(context.fPlayer, true)));
            return;
        }

        if (target.getId().equals(context.fPlayer.getId()) && !permAny) {
            TL.COMMAND_ADMIN_TARGETSELF.send(context.player);
            return;
        }

        // only perform a FPlayerJoinEvent when newLeader isn't actually in the faction
        if (target.getFaction() != targetFaction) {
            FPlayerJoinEvent event = new FPlayerJoinEvent(FPlayers.getInstance().getByPlayer(context.player), targetFaction, FPlayerJoinEvent.PlayerJoinReason.LEADER);
            Bukkit.getServer().getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
        }

        FPlayer admin = targetFaction.getFPlayerAdmin();

        // if target player is currently admin, demote and replace him
        if (target == admin) {
            targetFaction.promoteNewLeader();
            TL.COMMAND_ADMIN_DEMOTES.send(context.player, new Refactor("<victim>", target.describeTo(context.fPlayer, true)));
            TL.COMMAND_ADMIN_DEMOTED.send(target, new Refactor("<player>", context.player == null ? TL.GENERIC_SERVERADMIN.toString() : context.fPlayer.describeTo(target, true)));
            return;
        }

        // promote target player, and demote existing admin if one exists
        if (admin != null) {
            admin.setRole(Role.COLEADER);
        }

        Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, target.getPlayer(), Role.LEADER));
        target.setRole(Role.LEADER);
        TL.COMMAND_ADMIN_PROMOTES.send(context.player, new Refactor("<player>", target.describeTo(context.fPlayer, true)));

        // Inform all players
        for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
            TL.COMMAND_ADMIN_PROMOTED.send(fplayer, new Refactor("<player>", context.player == null ? TL.GENERIC_SERVERADMIN.toString() : context.fPlayer.describeTo(fplayer, true)), new Refactor("<victim>", target.describeTo(fplayer)), new Refactor("<faction>", targetFaction.describeTo(fplayer)));
        }
    }

    public TL getUsageTranslation() {
        return TL.COMMAND_ADMIN_DESCRIPTION;
    }

}