package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.menu.menus.RaidControlMenu;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.RaidTimer;

public class CmdRaidControl extends FCommand {

    public CmdRaidControl() {
        super();

        addAlias("rcontrol");
        addAlias("raidcontrol");
        optionalArgs.put("breach", null);
        optionalArgs.put("defender", null);

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
                .playerOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        if (context.args.isEmpty()) {
            new RaidControlMenu(context.player).displayMenu();
            return;
        }
        if (context.args.size() != 2 || !"breach".equalsIgnoreCase(context.argAsString(0))) {
            TL.COMMAND_RAIDCONTROL_USAGE.send(context.player);
            return;
        }
        Faction defender = Factions.getInstance().getByTag(context.argAsString(1));
        TL result = confirm(defender) ? TL.COMMAND_RAIDCONTROL_CONFIRMED : TL.COMMAND_RAIDCONTROL_UNAVAILABLE;
        result.send(context.player);
    }

    private boolean confirm(Faction defender) {
        if (!(defender instanceof MemoryFaction) || !defender.isNormal()) return false;
        Faction attacker;
        RaidSettings rules;
        synchronized (Factions.getInstance()) {
            rules = AtlasConfig.getInstance().getRaid();
            attacker = defender.getRaider();
            long now = GameTime.millis();
            if (!rules.isEnabled() || !rules.isReportsEnabled() || !rules.isConfirmBreaches()
                    || !RaidTimer.forPair(rules, attacker, defender, now).isPresent()
                    || !((MemoryFaction) defender).getRaidReports().confirm(attacker, defender, now)) return false;
        }
        if (rules.isReportsGateway()) RaidReports.notifyBoth(attacker, defender, GatewayEvent.BASE_BREACHED, "breached");
        return true;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAIDCONTROL_DESCRIPTION;
    }
}
