package com.massivecraft.factions.commands.media;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdDiscordSee extends FCommand {

    public CmdDiscordSee() {

        addAlias("discord");
        optionalArgs.put("faction", "your");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isDiscordCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.argIsSet(0) ? context.argAsFaction(0) : context.fPlayer.getFaction();

        if (faction == null || faction.isWilderness() || faction.isSafeZone() || faction.isWarZone()) {
            TL.COMMAND_MEDIA_DISCORD_SEE_FACTION_NOFACTION.send(context.player, new Refactor("<faction>", faction != null ? faction.getTag() : context.argAsString(0)));
            return;
        }

        if (faction.getPaypal() != null) {
            TL.COMMAND_MEDIA_DISCORD_SEE_FACTION_DISCORD.send(context.player, new Refactor("<faction>", faction.getTag()), new Refactor("<link>", faction.getDiscord()));
        } else {
            TL.COMMAND_MEDIA_DISCORD_SEE_FACTION_NOTSET.send(context.player, new Refactor("<faction>", faction.getTag()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MEDIA_DISCORD_SEE_DESCRIPTION;
    }
}
