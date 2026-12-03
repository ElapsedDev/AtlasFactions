package com.massivecraft.factions.menu;

import com.massivecraft.factions.FactionsPlugin;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.IntStream;

/**
 * Easily create new menus.
 */
@Getter
@Setter
public class Menu {

	/**
	 * Menu per player.
	 */
	private static final ConcurrentMap<UUID, Menu> MENUS = new ConcurrentHashMap<>();

	/*
	 * Holds all of our register'd executors.
	 */
	@Getter(AccessLevel.NONE)
	protected final Map<Integer, ClickRunnable> executors = new ConcurrentHashMap<>();

	private final Inventory inventory;
	private final UUID playerUUID;
	private final String title;
	private final int rows;
	private final MenuType type;

	private Runnable update;
	private CloseRunnable closeExecutor;

	public Menu(Player player, String title, int rows, MenuType type) {
		this.playerUUID = player.getUniqueId();
		this.title = title;
		this.rows = rows;
		this.inventory = Bukkit.createInventory(null, rows * 9, ChatColor.translateAlternateColorCodes('&', title));
		this.type = type;
	}

	// ------------------------------------------------------------------
	// Setting items
	// ------------------------------------------------------------------

	public void fillEmptyBypass(ItemStack item) {
		IntStream.range(0, getInventory().getSize())
				.filter(slot -> !hasExecutor(slot))
				.forEach(slot -> setItem(slot, item));
	}

	public void fillEmpty(ItemStack item) {
		IntStream.range(0, getInventory().getSize())
				.filter(slot -> getInventory().getItem(slot) == null)
				.forEach(slot -> setItem(slot, item));
	}

	public void setItem(int slot, Material material, ClickRunnable executor) {
		if (slot <= -1) return;
		setItem(slot, material);
		registerExecutors(slot, executor);
	}

	public void setItem(int slot, Material material) {
		if (slot <= -1) return;
		setItem(slot, new ItemStack(material));
	}

	public void setItem(int slot, ItemStack item, ClickRunnable executor) {
		if (slot <= -1) return;
		setItem(slot, item);
		registerExecutors(slot, executor);
	}

	public void setItem(int slot, ItemStack item) {
		if (slot <= -1) return;
		inventory.setItem(slot, item);
	}

	public void removeItem(int slot) {
		setItem(slot, Material.AIR);
		this.executors.remove(slot);
	}

	public void removeItem(int slot, ItemStack itemStack) {
		setItem(slot, itemStack);
		this.executors.remove(slot);
	}


	// ------------------------------------------------------------------
	// Managing menu
	// ------------------------------------------------------------------

	public void clearExecutors() {
		executors.clear();
	}

	public void registerExecutors(int slot, ClickRunnable executor) {
		executors.put(slot, executor);
	}

	public void register() {
		Menu previous = MENUS.put(playerUUID, this);

		if (previous != null && previous != this) previous.dispose();
	}

	public void destroy() {
		MENUS.remove(playerUUID, this);
		dispose();
	}

	public boolean execute(int slot, InventoryClickEvent event) {
		ClickRunnable executor = executors.get(slot);

		if (executor == null) return false;

		executor.execute(event);
		return true;
	}

	protected boolean hasExecutor(int slot) {
		return executors.containsKey(slot);
	}

	public Player getPlayer() {
		return Bukkit.getPlayer(playerUUID);
	}

	// ------------------------------------------------------------------
	// Displaying
	// ------------------------------------------------------------------

	public void displayMenu() {
		this.getPlayer().openInventory(getInventory());
		register();
	}

	public void update() {
		this.getInventory().getViewers().forEach(humanEntity -> ((Player) humanEntity).updateInventory());
	}

	public void menuUpdate(Runnable runnable) {
		this.update = runnable;
	}

	public Runnable menuUpdate() {
		return this.update;
	}

	protected void restoreItemLater(int slot, ItemStack item) {
		FactionsPlugin plugin = FactionsPlugin.getInstance();

		if (plugin == null || plugin.getTaskScheduler() == null) return;

		Player player = getPlayer();
		if (player == null) return;

		plugin.getTaskScheduler().runForEntityDelayed(
				"menu-item-restore-" + playerUUID + "-" + slot,
				player,
				20L * 3L,
				() -> {
					if (MENUS.get(playerUUID) != this) return;

					setItem(slot, item);
					update();
				}
		);
	}

	// ------------------------------------------------------------------
	// Static method
	// ------------------------------------------------------------------

	public static Menu getMenu(Player player) {
		return getMenu(player.getUniqueId());
	}

	public static Menu getMenu(UUID uuid) {
		return MENUS.get(uuid);
	}

	public static Collection<Menu> snapshot() {
		return new ArrayList<>(MENUS.values());
	}

	public static void clearPlayer(UUID playerId) {
		Menu menu = MENUS.remove(playerId);

		if (menu != null) menu.dispose();
	}

	public static void clearAll() {
		for (Menu menu : snapshot()) {
			menu.dispose();
		}

		MENUS.clear();
	}

	static int getOpenMenuCount() {
		return MENUS.size();
	}

	private void dispose() {
		executors.clear();
		update = null;
		closeExecutor = null;
	}

	@FunctionalInterface
	public interface ClickRunnable {
		void execute(InventoryClickEvent event);
	}

	@FunctionalInterface
	public interface CloseRunnable {
		void executeClose(InventoryCloseEvent event);
	}
}
