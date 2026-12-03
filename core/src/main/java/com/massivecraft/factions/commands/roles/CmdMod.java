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

public class CmdMod extends FCommand {

    public CmdMod() {
        super();
        addAlias("mod");
        addAlias("setmod");
        addAlias("officer");
        addAlias("setofficer");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.MOD)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer you = context.argAsBestFPlayerMatch(0);

        if (you == null) {
            AtlasMessage msg = new AtlasMessage(TL.COMMAND_MOD_CANDIDATES.toString()).color(ChatColor.GOLD);
            for (FPlayer player : context.faction.getFPlayersWhereRole(Role.NORMAL)) {
                String s = player.getName();
                msg.then(s + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_MOD_CLICKTOPROMOTE.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " mod " + s);
            }

            context.sendMessage(msg);
            return;
        }

        boolean permAny = Permission.MOD_ANY.has(context.sender, false);
        Faction targetFaction = you.getFaction();
        if (targetFaction != context.faction && !permAny) {
            TL.COMMAND_MOD_NOTMEMBER.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
            return;
        }

        if (context.fPlayer != null && context.fPlayer.getRole() != Role.LEADER && !permAny) {
            TL.COMMAND_MOD_NOTADMIN.send(context.player);
            return;
        }

        if (you == context.fPlayer && !permAny) {
            TL.COMMAND_MOD_SELF.send(context.player);
            return;
        }

        if (you.getRole() == Role.LEADER) {
            TL.COMMAND_MOD_TARGETISADMIN.send(context.player);
            return;
        }

        if (you.getRole() == Role.MODERATOR) {
            // Revoke
            Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, you.getPlayer(), Role.NORMAL));
            you.setRole(Role.NORMAL);
            TL.COMMAND_MOD_REVOKED.send(targetFaction, new Refactor("<player>", you.describeTo(targetFaction, true)));
            TL.COMMAND_MOD_REVOKES.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
        } else {
            // Give
            Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, you.getPlayer(), Role.MODERATOR));
            you.setRole(Role.MODERATOR);
            TL.COMMAND_MOD_PROMOTED.send(targetFaction, new Refactor("<player>", you.describeTo(targetFaction, true)));
            TL.COMMAND_MOD_PROMOTES.send(context.player, new Refactor("<player>", you.describeTo(context.fPlayer, true)));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MOD_DESCRIPTION;
    }

}
