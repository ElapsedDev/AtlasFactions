package com.massivecraft.factions.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;

public class MenuListener implements Listener {

	@EventHandler
	public void onInventoryClick(InventoryClickEvent event) {

		if (!(event.getWhoClicked() instanceof Player)) return;

		Player player = (Player) event.getWhoClicked();

		if (event.getInventory().getType() == InventoryType.PLAYER) return;

		Menu menu = Menu.getMenu(player);

		if (event.getInventory() == null || event.getCurrentItem() == null || menu == null) return;

		event.setCancelled(true);

		int rawSlot = event.getRawSlot();

		menu.execute(rawSlot, event);

	}


	@EventHandler
	public void onInventoryClose(InventoryCloseEvent event) {

		Player player = (Player) event.getPlayer();
		Menu menu = Menu.getMenu(player);

		if (menu == null || event.getInventory() != menu.getInventory()) return;

		Menu.CloseRunnable closeRunnable = menu.getCloseExecutor();

		menu.destroy();

		if (closeRunnable != null) closeRunnable.executeClose(event);

	}

}
