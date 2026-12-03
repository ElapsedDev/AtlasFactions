package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerLoginEvent;

public class FactionCommandListener implements Listener {

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {

        Player player = event.getPlayer();
        String message = event.getMessage();

        if (message.startsWith("/ff")) {

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

            if (!fPlayer.hasFaction()) return;

            message = message.replace("/ff ", "");
            message = message.replace("/ff", "");

            message = String.format(Conf.factionChatFormat, fPlayer.describeTo(fPlayer.getFaction()), message);

            for (FPlayer myPlayer : fPlayer.getFaction().getFPlayersWhereOnline(true)) {

                if (myPlayer.isIgnored(fPlayer.getId())) continue;

                TL.message(myPlayer, message);
            }


            event.setCancelled(true);
            return;
        }

        if (FactionsPlayerListener.preventCommand(event.getMessage(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerPreLogin(PlayerLoginEvent event) {
        FPlayers.getInstance().getByPlayer(event.getPlayer());
    }

}
