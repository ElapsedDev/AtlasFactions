package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.health.AdminHealthReport;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.util.logging.Level;

public class CmdHealth extends FCommand {

    public CmdHealth() {
        addAlias("health");

        this.requirements = new CommandRequirements.Builder(Permission.HEALTH).build();
    }

    @Override
    public void perform(CommandContext context) {
        try {
            AdminHealthReport report = AdminHealthReport.capture(FactionsPlugin.getInstance());

            TL.COMMAND_HEALTH_HEADER.send(context.sender);
            TL.COMMAND_HEALTH_ENTRY.send(
                    context.sender,
                    new Refactor("<severity>", color(report.getState())),
                    new Refactor("<label>", "Overall"),
                    new Refactor("<value>", report.getState().name())
            );

            for (AdminHealthReport.Section section : report.getSections()) {
                TL.COMMAND_HEALTH_SECTION.send(
                        context.sender,
                        new Refactor("<section>", section.getName())
                );

                for (AdminHealthReport.Entry entry : section.getEntries()) {
                    TL.COMMAND_HEALTH_ENTRY.send(
                            context.sender,
                            new Refactor("<severity>", color(entry.getSeverity())),
                            new Refactor("<label>", entry.getLabel()),
                            new Refactor("<value>", entry.getValue())
                    );
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            FactionsPlugin.getInstance().getLogger().log(
                    Level.SEVERE,
                    "Failed to generate the administrator health report.",
                    failure
            );
            TL.COMMAND_HEALTH_FAILED.send(context.sender);
        }
    }

    private String color(AdminHealthReport.State state) {
        switch (state) {
            case HEALTHY:
                return "&a";
            case DEGRADED:
                return "&e";
            case UNHEALTHY:
            default:
                return "&c";
        }
    }

    private String color(AdminHealthReport.Severity severity) {
        switch (severity) {
            case LIMITATION:
                return "&7";
            case WARNING:
                return "&e";
            case FAILURE:
                return "&c";
            case NORMAL:
            default:
                return "&a";
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_HEALTH_DESCRIPTION;
    }
}
