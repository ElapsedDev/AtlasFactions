package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.BrigadierProvider;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.ChatColor;

public class CmdAnnounce extends FCommand {

    public CmdAnnounce() {
        super();
        addAlias("ann");
        addAlias("announce");
        addAlias("broadcast");

        this.requiredArgs.add("message");

        this.requirements = new CommandRequirements.Builder(Permission.ANNOUNCE)
                .playerOnly()
                .memberOnly()
//                .brigadier(AnnounceBrigadier.class)
                .noErrorOnManyArgs()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        String prefix = ChatColor.GREEN + context.faction.getTag() + ChatColor.YELLOW + " [" + ChatColor.GRAY + context.player.getName() + ChatColor.YELLOW + "] " + ChatColor.RESET;
        String message = StringUtils.join(context.args, " ");

        for (FPlayer player : context.faction.getFPlayersWhereOnline(true)) {
            TL.message(player, prefix + message);
        }

        // Add for offline players.
        for (FPlayer fp : context.faction.getFPlayersWhereOnline(false)) {
            context.faction.addAnnouncement(fp, prefix + message);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ANNOUNCEMENT_DESCRIPTION;
    }

//    protected class AnnounceBrigadier implements BrigadierProvider {
//        @Override
//        public ArgumentBuilder<Object, ?> get(ArgumentBuilder<Object, ?> parent) {
//            return parent.then(RequiredArgumentBuilder.argument("message", StringArgumentType.greedyString()));
//        }
//    }

}
