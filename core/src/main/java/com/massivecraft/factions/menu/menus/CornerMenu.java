package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.logging.Level;

public class CornerMenu extends Menu {

    private final Player player;
    private final String key;
    private final FPlayer fPlayer;

    public CornerMenu(Player player, String key) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getCornerTitle(),
                AtlasConfig.getInstance().getMenu().getCornerPanelRows(key),
                MenuType.CORNER
        );

        this.player = player;
        this.key = key;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);

        init();
        menuUpdate(this::init);
    }

    public void init() {
        if (!AtlasConfig.getInstance().getFaction().isCornersCommand()) {
            getInventory().clear();
            clearExecutors();
            return;
        }


        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        int backButtonSlot = settings.getCornerBackSlot();
        setItem(
                backButtonSlot,
                ItemLibrary.getInstance().create(ItemIcons.GO_BACK),
                event -> new CornerPanelMenu(player).displayMenu()
        );

        String permission = settings.getCornerPermission();
        boolean canViewClaims = player.hasPermission(permission);

        MenuEntry.CornerPanel panel = settings.getCornerPanel(key);
        if (panel == null) {
            fillEmpty(ItemLibrary.getInstance().create(ItemIcons.CORNER_FILL));
            return;
        }

        for (MenuEntry.Corner corner : panel.getCorners()) {
            Location location = parseToLocation(corner.getLocation());
            if (location == null) continue;
            Faction faction = Board.getInstance().getFactionAt(new FLocation(location));

            ItemStack itemStack = new ItemBuilder(ItemLibrary.getInstance().create(corner))
                    .setLore(canViewClaims ? corner.getStaffLore() : corner.getRegularLore())
                    .placeholders(
                            new Refactor("<claimed>", faction.isSystemFaction() ? "&cUnclaimed" : "&aClaimed"),
                            new Refactor("<faction>", faction.getTag(fPlayer))
                    )
                    .build();

            setItem(corner.getSlot(), itemStack);
        }

        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.CORNER_FILL));
    }

    public static Location parseToLocation(String string) {
        if (string == null) return null;
        String[] data = string.split(":");
        try {
            int x = Integer.parseInt(data[0]);
            int y = Integer.parseInt(data[1]);
            int z = Integer.parseInt(data[2]);
            World world = Bukkit.getServer().getWorld(data[3]);
            return new Location(world, x, y, z);
        } catch (RuntimeException exception) {
            FactionsPlugin.getInstance().getLogger().log(
                    Level.WARNING,
                    "Unable to parse configured corner location '" + string
                            + "'. Expected x:y:z:world.",
                    exception
            );
            return null;
        }
    }
}
