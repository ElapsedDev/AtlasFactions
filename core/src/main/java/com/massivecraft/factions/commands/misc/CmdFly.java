package com.massivecraft.factions.commands.misc;


import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.tasks.FlyControl;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.WarmUpUtil;
import com.massivecraft.factions.message.TL;
import org.bukkit.ChatColor;

public class CmdFly extends FCommand {

    public CmdFly() {
        super();
        addAlias("fly");
        this.optionalArgs.put("on/off", "flip");

        this.requirements = new CommandRequirements.Builder(Permission.FLY_FLY)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.FLY)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isFlyCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        // Disabled by default.
        if (AtlasConfig.getInstance().getFaction().isSotw()) {
            context.player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cFly is disabled during release."));
            return;
        }

        if (!AtlasConfig.getInstance().getFly().isEnabled()) {
            TL.COMMAND_FLY_DISABLED.send(context.player);
            return;
        }

        if (!FlyControl.canFly(context.fPlayer, false)) return;

        if (context.fPlayer.checkIfNearbyEnemies()) {
            TL.COMMAND_FLY_ENEMY_NEAR.send(context.player);
            return;
        }


        if (context.args.size() == 1) {
            toggleFlight(context.argAsBool(0), context);
        } else {
            toggleFlight(context.fPlayer.isFlying(), context);
        }
    }

    private void toggleFlight(boolean toggle, CommandContext context) {

        if (toggle) {
            FlyControl.disableFly(context.fPlayer);
            return;
        }

        context.doWarmUp(WarmUpUtil.Warmup.FLIGHT, TL.WARMUPS_NOTIFY_FLIGHT, "Fly", () -> {
            FlyControl.enableFly(context.fPlayer);
        }, AtlasConfig.getInstance().getFly().getWarmup());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_FLY_DESCRIPTION;
    }

}
