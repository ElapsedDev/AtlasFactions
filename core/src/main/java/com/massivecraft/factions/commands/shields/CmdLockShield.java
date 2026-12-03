package com.massivecraft.factions.commands.shields;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Created by Peyton on 3/1/2021 9:47 PM.
 */
public class CmdLockShield extends FCommand {

    public CmdLockShield() {
        addAlias("lockshield");
        addAlias("shieldlock");

        this.requirements = new CommandRequirements.Builder(Permission.SHIELDS_ADMIN)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        boolean state = AtlasConfig.getInstance().getFaction().isShieldLock();
        AtlasConfig.getInstance().setShieldLock(!state);

        if (AtlasConfig.getInstance().getFaction().isShieldLock()) {
            TL.COMMAND_SHIELD_LOCK_SELF_ENABLE.send(context.player);

            for (Player player : Bukkit.getOnlinePlayers()) {
                TL.COMMAND_SHIELD_LOCK_ALL_ENABLE.send(player, new Refactor("<player>", context.player.getName()));
            }
        } else {
            TL.COMMAND_SHIELD_LOCK_SELF_DISABLE.send(context.player);
            for (Player player : Bukkit.getOnlinePlayers()) {
                TL.COMMAND_SHIELD_LOCK_ALL_DISABLE.send(player, new Refactor("<player>", context.player.getName()));
            }
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHIELD_LOCK_DESCRIPTION;
    }
}
