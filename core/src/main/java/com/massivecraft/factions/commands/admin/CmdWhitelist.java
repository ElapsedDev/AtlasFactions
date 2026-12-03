package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

import java.util.HashSet;
import java.util.Set;

public class CmdWhitelist extends FCommand {

    public static Set<String> whitelistedFactions = new HashSet<>();

    public CmdWhitelist() {
        super();

        addAlias("whitelist");

        this.requiredArgs.add("faction");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
                .playerOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        Faction faction = context.argAsFaction(0);

        whitelistedFactions.add(faction.getId());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_WHITELIST_DESCRIPTION;
    }
}
