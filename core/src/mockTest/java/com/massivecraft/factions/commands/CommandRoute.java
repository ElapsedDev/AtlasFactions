package com.massivecraft.factions.commands;

import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class CommandRoute {

    final FCommand command;
    final List<String> paths;

    private CommandRoute(FCommand command, List<String> paths) {
        this.command = command;
        this.paths = paths;
    }

    // Exercise the conditional command without pretending that a block history provider is installed.
    static List<CommandRoute> discover(FCmdRoot root) {
        boolean active = BlockHistoryHook.getStatus().isActive();
        assertEquals(active, root.subCommands.contains(root.cmdInspect));
        if (!active) root.addSubCommand(root.cmdInspect);

        List<CommandRoute> routes = new ArrayList<>();
        collect(routes, Collections.singletonList(""), root);
        return routes;
    }

    private static void collect(List<CommandRoute> routes, List<String> parents, FCommand parent) {
        for (FCommand child : parent.subCommands) {
            List<String> paths = new ArrayList<>();
            for (String prefix : parents) {
                for (String alias : child.getAliases()) paths.add((prefix + " " + alias).trim());
            }
            routes.add(new CommandRoute(child, paths));
            collect(routes, paths, child);
        }
    }

    String name() {
        return paths.get(0);
    }

    String signature() {
        CommandRequirements rules = command.requirements;
        int min = command.requiredArgs.size();
        String max = rules.errorOnManyArgs ? Integer.toString(min + command.optionalArgs.size()) : "*";
        String sender = rules.memberOnly ? "member" : rules.playerOnly ? "player" : "any";
        String prefix = name().substring(0, name().lastIndexOf(' ') + 1);
        return String.join(" | ", prefix + String.join(",", command.getAliases()),
                rules.permission.node.substring("factions.".length()), sender,
                rules.role == null ? "-" : rules.role.name(),
                rules.action == null ? "-" : rules.action.name(), min + ".." + max,
                rules.disableOnLock ? "locked" : "always");
    }
}
