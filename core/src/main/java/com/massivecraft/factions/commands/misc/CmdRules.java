package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

import java.util.List;
import java.util.Map;

public class CmdRules extends FCommand {
    public CmdRules() {
        super();
        addAlias("r");
        addAlias("rule");
        addAlias("rules");

        this.optionalArgs.put("add/remove/set/clear", "");

        this.requirements = new CommandRequirements.Builder(Permission.RULES)
                .playerOnly()
                .memberOnly()
                .noErrorOnManyArgs()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        if (!AtlasConfig.getInstance().getFaction().isRulesCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (context.args.size() == 0) {
            Map<Integer, String> rules = context.faction.getRulesMap();
            if (rules.size() == 0) {
                List<String> ruleList = AtlasConfig.getInstance().getFaction().getDefaultRules();
                TL.message(context.player, ruleList);
            } else {
                for (int i = 0; i <= rules.size() - 1; i++) {
                    TL.message(context.player, rules.get(i));
                }
            }

        }
        if (context.args.size() == 1) {
            if (context.args.get(0).equalsIgnoreCase("add")) {
                TL.COMMAND_RULES_ADD_INVALIDARGS.send(context.player);
            }
            if (context.args.get(0).equalsIgnoreCase("set")) {
                TL.COMMAND_RULES_SET_INVALIDARGS.send(context.player);
            }
            if (context.args.get(0).equalsIgnoreCase("remove")) {
                TL.COMMAND_RULES_REMOVE_INVALIDARGS.send(context.player);
            }
            if (context.args.get(0).equalsIgnoreCase("clear")) {
                context.faction.clearRules();
                TL.COMMAND_RULES_CLEAR_SUCCESS.send(context.player);
            }

        }
        if (context.args.size() >= 2) {
            if (context.args.get(0).equalsIgnoreCase("add")) {
                String message = "";
                StringBuilder string = new StringBuilder(message);
                for (int i = 1; i <= context.args.size() - 1; i++) {
                    string.append(" " + context.args.get(i));
                }
                context.faction.addRule(string.toString());
                TL.COMMAND_RULES_ADD_SUCCESS.send(context.player);
            }

            if (context.args.size() == 2) {
                if (context.args.get(0).equalsIgnoreCase("remove")) {
                    int index = context.argAsInt(1);
                    context.faction.removeRule(index - 1);
                    TL.COMMAND_RULES_REMOVE_SUCCESS.send(context.player);
                }
            }

        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RULES_DESCRIPTION;
    }
}
