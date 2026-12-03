package com.massivecraft.factions.commands.roles;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdSetDefaultRole extends FCommand {

    public CmdSetDefaultRole() {
        super();

        addAlias("defaultrole");
        addAlias("defaultrank");
        addAlias("default");
        addAlias("def");
        this.requiredArgs.add("role");

        this.requirements = new CommandRequirements.Builder(Permission.DEFAULTRANK)
                .withAction(PermissableAction.DEFAULT_RANK)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Role target = Role.fromString(context.argAsString(0).toUpperCase());
        if (target == null) {
            TL.COMMAND_SETDEFAULTROLE_INVALIDROLE.send(context.player, new Refactor("<role>", context.argAsString(0)));
            return;
        }

        if (target == Role.LEADER) {
            TL.COMMAND_SETDEFAULTROLE_NOTTHATROLE.send(context.player, new Refactor("<role>", context.argAsString(0)));
            return;
        }


        context.faction.setDefaultRole(target);
        TL.COMMAND_SETDEFAULTROLE_SUCCESS.send(context.player, new Refactor("<role>", target.nicename));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SETDEFAULTROLE_DESCRIPTION;
    }
}
