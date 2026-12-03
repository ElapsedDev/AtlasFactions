package com.massivecraft.factions.commands.roles;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRoleAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.ChatColor;

public class CmdColeader extends FCommand {
    public CmdColeader() {
        super();
        addAlias("co");
        addAlias("setcoleader");
        addAlias("coleader");
        addAlias("setco");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.COLEADER)
                .memberOnly()
                .withRole(Role.LEADER)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (context.faction.isSystemFaction()) return;

        FPlayer you = context.argAsBestFPlayerMatch(0);

        if (you == null) {
            AtlasMessage msg = new AtlasMessage(TL.COMMAND_COLEADER_CANDIDATES.toString()).color(ChatColor.GOLD);
            for (FPlayer player : context.faction.getFPlayersWhereRole(Role.NORMAL)) {
                String s = player.getName();
                msg.then(s + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_MOD_CLICKTOPROMOTE.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " coleader " + s);
            }
            for (FPlayer player : context.faction.getFPlayersWhereRole(Role.MODERATOR)) {
                String s = player.getName();
                msg.then(s + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_MOD_CLICKTOPROMOTE.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " coleader " + s);
            }

            context.sendMessage(msg);
            return;
        }

        boolean permAny = Permission.COLEADER_ANY.has(context.sender, false);
        Faction targetFaction = you.getFaction();

        if (targetFaction != context.faction && !permAny) {
            TL.COMMAND_MOD_NOTMEMBER.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
            return;
        }

        if (context.fPlayer != null && context.fPlayer.getRole() != Role.LEADER && !permAny) {
            TL.COMMAND_COLEADER_NOTADMIN.send(context.player);
            return;
        }

        if (you == context.fPlayer && !permAny) {
            TL.COMMAND_COLEADER_SELF.send(context.player);
            return;
        }

        if (you.getRole() == Role.LEADER) {
            TL.COMMAND_COLEADER_TARGETISADMIN.send(context.player);
            return;
        }

        if (you.getRole() == Role.COLEADER) {
            // Revoke

            Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, you.getPlayer(), Role.MODERATOR));
            you.setRole(Role.MODERATOR);
            TL.COMMAND_COLEADER_REVOKED.send(targetFaction, new Refactor("<player>", you.describeTo(targetFaction, true)));
            TL.COMMAND_COLEADER_REVOKES.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
        } else {
            // Give
            Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, you.getPlayer(), Role.COLEADER));
            you.setRole(Role.COLEADER);
            TL.COMMAND_COLEADER_PROMOTED.send(targetFaction, new Refactor("<player>", you.describeTo(targetFaction, true)));
            TL.COMMAND_COLEADER_PROMOTES.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_COLEADER_DESCRIPTION;
    }
}
