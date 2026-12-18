package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;

public final class CmdApi extends FCommand {

    public CmdApi() {
        addAlias("api");
        optionalArgs.put("read|hooks|revoke", null);
        optionalArgs.put("fingerprint", null);
        requirements = new CommandRequirements.Builder(Permission.API).memberOnly().withRole(Role.LEADER).build();
    }

    @Override
    public void perform(CommandContext context) {
        GatewayBridge gateway = FactionsPlugin.getInstance().getGateway();
        if (!gateway.enabled() || !context.faction.isNormal() || context.fPlayer.isAlt()
                || context.faction.getFPlayerLeader() != context.fPlayer || !Permission.API.has(context.player)
                || !CommandRestrictions.allows(context, "api")) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        if (context.args.isEmpty()) {
            (gateway.connected() ? TL.COMMAND_API_CONNECTED : TL.COMMAND_API_OFFLINE).send(context.player);
            return;
        }
        String scope = context.args.get(0);
        String hash = context.args.size() == 2 ? context.args.get(1) : "";
        boolean valid = scope.equals("revoke") && context.args.size() == 1;
        if (hash.matches("[A-Za-z0-9_-]{43}")) {
            valid = scope.equals("read") || (scope.equals("hooks") && Permission.API_HOOKS.has(context.player));
        }
        if (!valid) {
            TL.COMMAND_API_USAGE.send(context.player);
            return;
        }
        (gateway.authorize(context.faction, scope, hash) ? TL.COMMAND_API_QUEUED : TL.COMMAND_API_BUSY).send(context.player);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_API_DESCRIPTION;
    }
}
