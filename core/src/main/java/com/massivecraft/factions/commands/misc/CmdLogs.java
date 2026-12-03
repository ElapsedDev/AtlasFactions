package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.menu.menus.AuditLogMenu;
import com.massivecraft.factions.menu.menus.AuditLogPanelMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdLogs extends FCommand {

    public CmdLogs() {
        addAlias("logs");
        addAlias("log");

        this.optionalArgs.put("logs", "log-type");


        this.requirements = new CommandRequirements.Builder(Permission.AUDIT)
                .withAction(PermissableAction.AUDIT)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isLogsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }


        if (context.args.size() >= 1) {
            try {

                FactionAction logType = FactionAction.valueOf(context.argAsString(0).toUpperCase());

                new AuditLogMenu(context.player, logType).displayMenu();
                return;
            } catch (NullPointerException ignored) {

                TL.COMMAND_LOGS_INVALIDLOG.send(context.player);
                return;
            }
        }


        new AuditLogPanelMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_LOGS_DESCRIPTION;
    }
}
