package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TrackerCache implements Runnable {

    @Override
    public void run() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        TaskScheduler scheduler = plugin.getTaskScheduler();

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            scheduler.runForEntity(
                    "tracker-cache-" + player.getUniqueId(),
                    player,
                    () -> update(player)
            );
        }
    }

    private void update(Player player) {
        if (!player.isOnline()) return;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        if (!fPlayer.hasFaction() || fPlayer.getFaction().isSystemFaction()) {
            TrackerUpdate.untrack(player.getUniqueId());
            return;
        }

        if (!fPlayer.getSetting(SettingsMenu.FactionSettings.TRACKER)) {
            TrackerUpdate.untrack(player.getUniqueId());
            return;
        }

        Map<UUID, Relation> cachedData = new HashMap<>();

        for (Entity entity : player.getNearbyEntities(32, 55, 32)) {

            if (!(entity instanceof Player)) continue;

            FPlayer target = FPlayers.getInstance().getByPlayer((Player) entity);

            if (!target.hasFaction() || target.getFaction().isSystemFaction()) continue;

            cachedData.put(
                    entity.getUniqueId(),
                    target.getFaction().getRelationTo(fPlayer)
            );
        }

        TrackerUpdate.track(player.getUniqueId(), new CachedPlayers(cachedData));
    }
}
