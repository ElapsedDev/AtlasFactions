package com.massivecraft.factions.commands.chat;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.commands.BrigadierProvider;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.TL;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

public class CmdChat extends FCommand {

    public CmdChat() {
        super();

        addAlias("chat");
        addAlias("c");

        this.optionalArgs.put("mode", "next");

        this.requirements = new CommandRequirements.Builder(Permission.CHAT)
                .playerOnly()
                .memberOnly()
//                .brigadier(ChatBrigadier.class)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!Conf.factionOnlyChat) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        String modeString = context.argAsString(0);
        FactionChatMode modeTarget = context.fPlayer.getChatMode().getNext();

        if (modeString != null) {
            switch (modeString.toLowerCase()) {
                case "p":
                    modeTarget = FactionChatMode.PUBLIC;
                    break;
                case "a":
                    modeTarget = FactionChatMode.ALLIANCE;
                    break;
                case "m":
                    if (!context.fPlayer.getRole().isAtLeast(Role.MODERATOR)) {
                        TL.COMMAND_CHAT_MOD_ONLY.send(context.player);
                        return;
                    }
                    modeTarget = FactionChatMode.MOD;
                    break;
                case "f":
                    modeTarget = FactionChatMode.FACTION;
                    break;
                case "t":
                    modeTarget = FactionChatMode.TRUCE;
                    break;
                default:
                    TL.COMMAND_CHAT_INVALIDMODE.send(context.player);
                    return;
            }
        }

        context.fPlayer.setChatMode(modeTarget);

        switch (context.fPlayer.getChatMode()) {
            case MOD:
                TL.COMMAND_CHAT_MODE_MOD.send(context.player);
                break;
            case PUBLIC:
                TL.COMMAND_CHAT_MODE_PUBLIC.send(context.player);
                break;
            case ALLIANCE:
                TL.COMMAND_CHAT_MODE_ALLIANCE.send(context.player);
                break;
            case TRUCE:
                TL.COMMAND_CHAT_MODE_TRUCE.send(context.player);
                break;
            default:
                TL.COMMAND_CHAT_MODE_FACTION.send(context.player);
                break;
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CHAT_DESCRIPTION;
    }

//    protected static class ChatBrigadier implements BrigadierProvider {
//        @Override
//        public ArgumentBuilder<Object, ?> get(ArgumentBuilder<Object, ?> parent) {
//            return parent.then(LiteralArgumentBuilder.literal("public"))
//                    .then(LiteralArgumentBuilder.literal("mod"))
//                    .then(LiteralArgumentBuilder.literal("alliance"))
//                    .then(LiteralArgumentBuilder.literal("faction"))
//                    .then(LiteralArgumentBuilder.literal("truce"));
//        }
//    }

}