package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public class FactionShop extends Menu {

    private final Player player;
    private final FPlayer member;
    private final Faction faction;
    private MenuSettings displayedSettings;
    private int displayedDiscount;

    public FactionShop(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getShopTitle(),
                AtlasConfig.getInstance().getMenu().getShopRows(),
                MenuType.FACTION_SHOP
        );
        this.player = player;
        this.member = FPlayers.getInstance().getByPlayer(player);
        this.faction = member.getFaction();
        init();
        menuUpdate(this::init);
    }

    public void init() {
        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        int discount = Progression.bonus(faction, Effect.SHOP_DISCOUNT);
        if (displayedSettings == settings && displayedDiscount == discount) return;
        displayedDiscount = discount;
        displayedSettings = settings;
        clearExecutors();
        getInventory().clear();
        for (MenuEntry.Shop item : settings.getShopItems()) {
            if (item.getSlot() >= getInventory().getSize()) continue;
            int cost = price(item, discount);
            setItem(item.getSlot(), ItemLibrary.getInstance().create(item,
                    line -> formatPrice(line, item, cost)), event -> purchase(settings, item, cost));
        }
    }

    private int price(MenuEntry.Shop item, int discount) {
        return item.getCost() - (int) ((long) item.getCost() * discount / 100);
    }

    private String formatPrice(String line, MenuEntry.Shop item, int cost) {
        // Older bundled offers used a literal number in this line.
        if (line.matches("&6&l\\* &ePrice: &f[0-9]+ Points")) return "&6&l* &ePrice: &f" + cost + " Points";
        return line.replace("<cost>", Integer.toString(cost))
                .replace("<level>", Integer.toString(item.getMinimumLevel()));
    }

    private void purchase(MenuSettings settings, MenuEntry.Shop item, int cost) {
        AtlasConfig config = AtlasConfig.getInstance();
        if (config.getMenu() != settings || !config.getFaction().isFactionShopCommand()
                || !faction.isNormal() || member.getFaction() != faction || !player.isOnline()
                || (!player.isOp() && !member.isAdminBypassing() && !Permission.SHOP.has(player))) {
            TL.COMMAND_SHOP_UNAVAILABLE.send(player);
            return;
        }

        if (item.getMinimumLevel() > 0) {
            int level = faction instanceof MemoryFaction
                    ? ((MemoryFaction) faction).getProgress().level(config.getFaction().getProgression()) : 0;
            if (level < item.getMinimumLevel()) {
                TL.COMMAND_SHOP_LEVEL.send(player, new Refactor("<level>", item.getMinimumLevel()));
                return;
            }
        }

        List<String> commands = new ArrayList<>();
        for (String template : item.getCommands()) {
            String command = template.trim().replace("<player>", player.getName());
            if (!available(command)) {
                TL.print(Level.WARNING, "Unavailable shop command for offer " + item.getId()
                        + " at command " + (commands.size() + 1) + ". No points were spent.");
                TL.COMMAND_SHOP_UNAVAILABLE.send(player);
                return;
            }
            commands.add(command);
        }

        synchronized (faction) {
            if (cost != price(item, Progression.bonus(faction, Effect.SHOP_DISCOUNT))) {
                TL.COMMAND_SHOP_UNAVAILABLE.send(player);
                return;
            }
            if (faction.getPoints() < cost) {
                TL.COMMAND_SHOP_NOTENOUGH.send(player);
                return;
            }
            faction.subtractPoints(cost);
        }

        for (int index = 0; index < commands.size(); index++) {
            try {
                // Bukkit reports command lookup and dispatch. The executor's return value is not exposed.
                if (Bukkit.dispatchCommand(Bukkit.getConsoleSender(), commands.get(index))) continue;
            } catch (RuntimeException failure) {
                review(item, cost, index, failure.getClass().getSimpleName());
                return;
            }
            if (index == 0) {
                synchronized (faction) {
                    faction.addPoints(cost);
                }
                TL.COMMAND_SHOP_UNAVAILABLE.send(player);
            } else {
                review(item, cost, index, "dispatch rejected");
            }
            return;
        }
        TL.COMMAND_SHOP_PURCHASE.send(player);
    }

    private boolean available(String command) {
        String label = command.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        PluginCommand registered = Bukkit.getPluginCommand(label);
        if (registered != null) {
            return registered.getPlugin().isEnabled() && registered.testPermissionSilent(Bukkit.getConsoleSender());
        }
        // Vanilla commands have help topics but are not Bukkit PluginCommands.
        return Bukkit.getHelpMap().getHelpTopic("/" + label) != null;
    }

    private void review(MenuEntry.Shop item, int cost, int index, String reason) {
        // An earlier command or the throwing plugin may already have granted the reward.
        TL.print(Level.SEVERE, "Shop delivery needs review for faction " + faction.getId()
                + ", player " + player.getUniqueId() + ", offer " + item.getId()
                + ", cost " + cost + ", command " + (index + 1) + "/" + item.getCommands().size()
                + " (" + reason + "). Points retained. Check delivery before refunding.");
        TL.COMMAND_SHOP_REVIEW.send(player);
    }
}
