package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CmdLockSpawners extends FCommand {

    public CmdLockSpawners() {
        super();

        addAlias("lockspawners");
        addAlias("spawnerlock");

        this.requirements = new CommandRequirements.Builder(Permission.LOCKSPAWNERS)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        boolean state = AtlasConfig.getInstance().getFaction().isSpawnerLock();
        AtlasConfig.getInstance().setSpawnerLock(!state);

        if (AtlasConfig.getInstance().getFaction().isSpawnerLock()){
            TL.COMMAND_SPAWNERLOCK_SELF_ENABLE.send(context.player);
            for (Player player : Bukkit.getOnlinePlayers()) {
                TL.COMMAND_SPAWNERLOCK_ALL_ENABLE.send(player, new Refactor("<player>", context.player.getName()));
            }
        } else {
            TL.COMMAND_SPAWNERLOCK_SELF_DISABLE.send(context.player);
            for (Player player : Bukkit.getOnlinePlayers()) {
                TL.COMMAND_SPAWNERLOCK_ALL_DISABLE.send(player, new Refactor("<player>", context.player.getName()));
            }
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SPAWNERLOCK_DESCRIPTION;
    }

}
