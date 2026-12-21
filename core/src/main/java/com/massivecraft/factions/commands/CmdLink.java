package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;

import java.security.SecureRandom;

public final class CmdLink extends FCommand {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public CmdLink() {
        addAlias("link");
        optionalArgs.put("reset|revoke|chat|serverchat|control|profile|faction", null);
        requirements = new CommandRequirements.Builder(Permission.LINK).memberOnly().build();
    }

    @Override
    public void perform(CommandContext context) {
        GatewayBridge gateway = FactionsPlugin.getInstance().getGateway();
        if (!gateway.enabled() || !context.faction.isNormal() || context.fPlayer.isAlt()
                || !Permission.LINK.has(context.player) || !CommandRestrictions.allows(context, "link")) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        boolean reset = context.args.size() == 1 && "reset".equalsIgnoreCase(context.args.get(0));
        if (context.args.size() == 1 && "revoke".equalsIgnoreCase(context.args.get(0))) {
            GatewayBridge.playerDeparted(context.faction, context.fPlayer.getId());
            TL.COMMAND_LINK_REVOKED.send(context.player);
            return;
        }
        if (!reset && context.args.size() == 1) {
            String option = context.args.get(0).toLowerCase(java.util.Locale.ROOT);
            if (option.matches("chat|serverchat|control|profile|faction")) {
                Boolean enabled = gateway.togglePortal(context.fPlayer, option);
                if (enabled == null) TL.COMMAND_LINK_PORTAL_UNAVAILABLE.send(context.player);
                else TL.COMMAND_LINK_PORTAL.send(context.player,
                        new Refactor("<option>", approvalLabel(option)),
                        new Refactor("<status>", enabled ? "enabled" : "disabled"));
                return;
            }
        }
        if (!reset && !context.args.isEmpty()) {
            TL.COMMAND_LINK_USAGE.send(context.player);
            return;
        }
        String code = privateCode();
        if (reset) {
            if (gateway.resetPlayer(context.fPlayer, code)) {
                TL.COMMAND_LINK_RESET.send(context.player, new Refactor("<code>", code));
            } else {
                TL.COMMAND_LINK_RESET_UNAVAILABLE.send(context.player);
            }
        } else if (!gateway.linkPlayer(context.fPlayer, code)) {
            TL.COMMAND_LINK_BUSY.send(context.player);
        } else {
            TL.COMMAND_LINK_CODE.send(context.player, new Refactor("<code>", code));
        }
    }

    private static String approvalLabel(String option) {
        switch (option) {
            case "profile":
            case "faction": return "public " + option;
            case "chat": return "faction chat";
            case "serverchat": return "public server chat";
            default: return option;
        }
    }

    private static String privateCode() {
        StringBuilder code = new StringBuilder(16);
        for (int i = 0; i < 16; i++) code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return code.toString();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_LINK_DESCRIPTION;
    }
}
