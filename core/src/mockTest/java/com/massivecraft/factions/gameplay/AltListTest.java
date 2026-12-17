package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AltListTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE);
        faction = create(leader, "Ember");
    }

    @Test
    void listShowsJoinedAltsButNeverPendingInvitesOrRegularMembers() {
        PlayerMock alt = player("Bob", Permission.ALTS);
        PlayerMock pending = player("Casey");
        dispatch(leader, "alt invite Bob");
        dispatch(alt, "alt join Ember");
        dispatch(leader, "alt invite Casey");
        assertTrue(faction.getAltPlayers().contains(member(alt)));
        dispatch(leader, "alt list");
        Menu menu = Menu.getMenu(leader);
        assertNotNull(menu);
        assertEquals(MenuType.FACTION_ALTS, menu.getType());
        assertEquals(menu.getInventory(), leader.getOpenInventory().getTopInventory());
        assertTrue(title(menu, 0).contains("Bob"));
        assertFalse(menu.getInventory().getItem(0).getItemMeta().hasLore());
        assertNotEquals(Material.PLAYER_HEAD, menu.getInventory().getItem(1).getType());
        assertTrue(faction.altInvited(member(pending)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"kick Bob", "ban Bob", "alt kick Bob", "leave"})
    void removingAnAltUpdatesBothTheOpenMenuAndTheCapacityCount(String command) {
        PlayerMock alt = player("Bob", Permission.ALTS, Permission.LEAVE);
        dispatch(leader, "alt invite Bob");
        dispatch(alt, "alt join Ember");
        dispatch(leader, "alt list");
        Menu menu = Menu.getMenu(leader);
        assertNotNull(menu);
        assertTrue(title(menu, 0).contains("Bob"));

        dispatch(command.equals("leave") ? alt : leader, command);
        assertFalse(member(alt).hasFaction(), () -> messages(leader));
        assertFalse(member(alt).isAlt());
        assertTrue(faction.getAltPlayers().isEmpty());
        menu.menuUpdate().run();
        assertTrue(title(menu, 22).contains("No alts"));
        assertNotEquals(Material.PLAYER_HEAD, menu.getInventory().getItem(0).getType());
        assertTrue(faction.getFPlayers().contains(member(leader)));
    }

    @Test
    void cancelledKickKeepsTheAltInTheFaction() {
        PlayerMock alt = player("Bob", Permission.ALTS);
        dispatch(leader, "alt invite Bob");
        dispatch(alt, "alt join Ember");
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void cancelKick(FPlayerLeaveEvent event) {
                event.setCancelled(true);
            }
        }, plugin);

        dispatch(leader, "kick Bob");
        assertEquals(faction, member(alt).getFaction());
        assertTrue(member(alt).isAlt());
        assertTrue(faction.getAltPlayers().contains(member(alt)));
    }

    @Test
    void emptyRosterShowsAnExplanationAndRefreshesWhenAnAltJoins() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "alt-settings.alt-menu.list-entry", null);
        ConfigurationTestFiles.set(plugin, "menus.yml", "alt-settings.alt-menu.empty", null);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "alt list");
        Menu menu = Menu.getMenu(leader);
        assertNotNull(menu);
        assertTrue(title(menu, 22).contains("No alts"));
        assertFalse(menu.execute(22, null));
        PlayerMock alt = player("Bob", Permission.ALTS);
        dispatch(leader, "alt invite Bob");
        dispatch(alt, "alt join Ember");
        menu.menuUpdate().run();
        assertTrue(title(menu, 0).contains("Bob"));
        assertFalse(title(menu, 22).contains("No alts"));
    }

    @Test
    void pagesStayOrderedAndRefreshWhenTheLastPageDisappears() {
        FPlayer last = null;
        for (int i = 100; i <= 145; i++) {
            last = member(player("Alt" + i));
            last.setAlt(true);
            last.setFaction(faction, true);
        }
        dispatch(leader, "alt list");
        Menu menu = Menu.getMenu(leader);
        assertNotNull(menu);
        assertTrue(title(menu, 0).contains("Alt100"));
        assertTrue(title(menu, 44).contains("Alt144"));
        assertFalse(menu.execute(47, null));
        assertTrue(menu.execute(51, null));
        assertTrue(title(menu, 0).contains("Alt145"));
        assertNotEquals(Material.PLAYER_HEAD, menu.getInventory().getItem(1).getType());
        assertFalse(menu.execute(51, null));
        assertTrue(menu.execute(47, null));
        assertTrue(title(menu, 0).contains("Alt100"));
        assertTrue(menu.execute(51, null));

        assertTrue(faction.removeAltPlayer(last));
        menu.menuUpdate().run();
        assertTrue(title(menu, 44).contains("Alt144"));
        assertFalse(menu.execute(47, null));
        assertFalse(menu.execute(51, null));
    }

    @Test
    void listRequiresFactionAccessAndTheFeatureSwitch() {
        PlayerMock viewer = player("Viewer", Permission.ALTS);
        member(viewer).setFaction(faction, false);
        member(viewer).setRole(Role.RECRUIT);
        faction.setPermission(Role.RECRUIT, PermissableAction.ALT_LIST, Access.DENY);
        dispatch(viewer, "alt list");
        assertNull(Menu.getMenu(viewer));
        faction.setPermission(Role.RECRUIT, PermissableAction.ALT_LIST, Access.ALLOW);
        faction.setPermission(Role.RECRUIT, PermissableAction.ALT_KICK, Access.DENY);
        FPlayer alt = member(player("Bob"));
        alt.setAlt(true);
        alt.setFaction(faction, true);
        dispatch(viewer, "alts list");
        Menu menu = Menu.getMenu(viewer);
        assertNotNull(menu);
        assertTrue(title(menu, 0).contains("Bob"));
        assertFalse(menu.execute(0, null), "Listing alts must not grant control of another player");
        faction.setPermission(Role.RECRUIT, PermissableAction.ALT_LIST, Access.DENY);
        menu.menuUpdate().run();
        assertNull(Menu.getMenu(viewer));
        faction.setPermission(Role.RECRUIT, PermissableAction.ALT_LIST, Access.ALLOW);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.alt", false);
        AtlasConfig.getInstance().reload();
        dispatch(viewer, "alt list");
        assertNull(Menu.getMenu(viewer));
        assertTrue(messages(viewer).contains("currently disabled"));
    }

    private String title(Menu menu, int slot) {
        return menu.getInventory().getItem(slot).getItemMeta().getDisplayName();
    }
}
