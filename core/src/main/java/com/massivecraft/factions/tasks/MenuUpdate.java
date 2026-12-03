package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.entity.Player;

public class MenuUpdate implements Runnable {

    @Override
    public void run() {
        TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();

        for (Menu menu : Menu.snapshot()) {
            if (menu == null || menu.menuUpdate() == null) continue;

            Player player = menu.getPlayer();
            if (player == null) {
                menu.destroy();
                continue;
            }

            scheduler.runForEntity(
                    "menu-update-" + player.getUniqueId(),
                    player,
                    () -> {
                        if (Menu.getMenu(player) != menu || menu.menuUpdate() == null) return;
                        menu.menuUpdate().run();
                    }
            );
        }
    }
}
