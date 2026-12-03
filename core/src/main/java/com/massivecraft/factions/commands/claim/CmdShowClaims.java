package com.massivecraft.factions.commands.claim;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ListMultimap;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdShowClaims extends FCommand {

    public CmdShowClaims() {
        addAlias("showclaims");
        addAlias("showclaim");

        this.requirements = new CommandRequirements.Builder(Permission.SHOWCLAIMS)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        TL.COMMAND_SHOWCLAIMS_HEADER.send(context.player, new Refactor("<faction>", context.faction.describeTo(context.fPlayer)));
        ListMultimap<String, String> chunkMap = ArrayListMultimap.create();
        String format = TL.COMMAND_SHOWCLAIMS_CHUNKSFORMAT.toString();
        for (FLocation fLocation : context.faction.getAllClaims()) {
            chunkMap.put(fLocation.getWorldName(), format.replace("{x}", fLocation.getX() + "").replace("{z}", fLocation.getZ() + ""));
        }
        for (String world : chunkMap.keySet()) {
            String message = TL.COMMAND_SHOWCLAIMS_FORMAT.toString(new Refactor("<world>", world));
            // made {chunks} blank as I removed the placeholder and people wont update their config :shrug:
            TL.message(context.player, message, new Refactor("<chunks>", ""));
            StringBuilder chunks = new StringBuilder();
            for (String chunkString : chunkMap.get(world)) {
                chunks.append(chunkString).append(", ");
                if (chunks.toString().length() >= 2000) {
                    TL.message(context.player, chunks.toString());
                    chunks.setLength(0);
                }
            }
            if (chunks.length() != 0) TL.message(context.player, chunks.toString());
            TL.message(context.player, "");
        }


    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHOWCLAIMS_DESCRIPTION;
    }

}
