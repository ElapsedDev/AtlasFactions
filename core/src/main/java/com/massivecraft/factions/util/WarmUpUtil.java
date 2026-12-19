package com.massivecraft.factions.util;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.economy.EconomyIntegration;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.spi.WarmupScheduler;
import com.massivecraft.factions.structure.FactionWarp;
import org.bukkit.entity.Player;

import java.util.logging.Level;

public class WarmUpUtil {

    /**
     * @param player         The player to notify.
     * @param translationKey The translation key used for notifying.
     * @param action         The action, inserted into the notification message.
     * @param runnable       The task to run after the delay. If the delay is 0, the task is instantly ran.
     * @param delay          The time used, in seconds, for the delay.
     *                       <p>
     *                       note: for translations: %s = action, %d = delay
     */
    public static void process(
            FPlayer player,
            Warmup warmup,
            TL translationKey,
            String action,
            final Runnable runnable,
            long delay
    ) {
        if (delay > 0 && (warmup == Warmup.HOME || warmup == Warmup.WARP)) {
            int discount = Progression.bonus(player.getFaction(), Effect.TRAVEL);
            delay -= delay * discount / 100;
        }
        if (delay > 0) {
            if (player.isWarmingUp()) {
                TL.WARMUPS_ALREADY.send(player);
            } else {
                translationKey.send(player, new Refactor("<action>", action), new Refactor("<delay>", delay));
                int id = WarmupScheduler.schedule(player.getPlayer(), () -> {
                    player.stopWarmup();
                    runnable.run();
                }, delay * 20);
                player.addWarmup(warmup, id);
            }
        } else {
            runnable.run();
        }
    }

    public static void warp(FPlayer member, Faction faction, String name, FactionWarp warp, long delay) {
        warp(member, faction, name, warp, delay, 0);
    }

    public static void warp(FPlayer member, Faction faction, String name, FactionWarp warp, long delay, double fee) {
        Player player = member.getPlayer();
        if (player == null) return;
        if (!Double.isFinite(fee) || fee < 0) {
            TL.COMMAND_VAULT_MONEY_FAILED.send(member);
            return;
        }
        if (fee > 0 && !EconomyHook.getInstance().hasAtLeast(player, fee)) {
            TL.GENERIC_NOTENOUGHMONEY.send(member);
            return;
        }
        String password = warp.getPassword();
        process(member, Warmup.WARP, TL.WARMUPS_NOTIFY_TELEPORT, name, () -> {
            if (!player.isOnline() || member.getPlayer() != player || member.getFaction() != faction) return;
            if (faction.getWarp(name) != warp || !password.equals(warp.getPassword())) {
                TL.COMMAND_FWARP_INVALID_WARP.send(member, new Refactor("<name>", name));
                return;
            }
            if (teleport(player, member, warp, fee)) {
                TL.COMMAND_FWARP_WARPED.send(member, new Refactor("<name>", name));
            }
        }, delay);
    }

    private static boolean teleport(Player player, FPlayer member, FactionWarp warp, double fee) {
        if (fee == 0) return player.teleport(warp.getLocation());

        // Wait for the warmup and destination checks before withdrawing the fee.
        EconomyIntegration economy = EconomyHook.getInstance();
        if (!economy.modifyMoney(member, -fee, TL.COMMAND_FWARP_TOWARP.toString(),
                TL.COMMAND_FWARP_FORWARPING.toString())) {
            TL.COMMAND_VAULT_MONEY_FAILED.send(member);
            return false;
        }

        boolean travelled = false;
        try {
            travelled = player.teleport(warp.getLocation());
            return travelled;
        } finally {
            if (!travelled && !economy.modifyMoney(member, fee)) {
                TL.print(Level.SEVERE, "Warp refund failed for player " + member.getId()
                        + ", amount " + fee + ". Review the economy transaction.");
                TL.COMMAND_FWARP_REFUND_FAILED.send(member);
            }
        }
    }

    public enum Warmup {
        HOME, WARP, FLIGHT, BANNER, CHECKPOINT
    }

}
