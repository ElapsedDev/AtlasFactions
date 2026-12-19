package com.massivecraft.factions.gameplay;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.listeners.FactionsPlayerListener;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerActionsTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.CHAT, Permission.RULES, Permission.STEALTH,
                Permission.MONITOR_LOGINS, Permission.MONITOR_SPAWNERS, Permission.TERRITORY_TITLES,
                Permission.MAP, Permission.MAPHEIGHT, Permission.SEECHUNK, Permission.TOGGLE_ALLIANCE_CHAT);
        faction = create(leader, "River");
    }

    @Test
    void outsidersCannotBreakBlocksInClaimedLand() {
        PlayerMock outsider = player("Bob", Permission.BYPASS);
        dispatch(leader, "claim");
        Block block = leader.getLocation().getBlock();
        block.setType(Material.STONE);
        assertFalse(breakCancelled(leader, block));
        assertTrue(breakCancelled(outsider, block));
        dispatch(outsider, "bypass on");
        assertFalse(breakCancelled(outsider, block));
        dispatch(outsider, "bypass off");
        assertTrue(breakCancelled(outsider, block));
    }

    private boolean breakCancelled(PlayerMock player, Block block) {
        BlockBreakEvent event = new BlockBreakEvent(block, player);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void unmappedHeldItemStillChecksContainerAndBuildAccess() {
        PlayerMock outsider = player("Bob");
        dispatch(leader, "claim");
        Block block = leader.getLocation().getBlock();
        // The pinned mock API has no Paper 26 items. Use an unmapped name to exercise the same lookup miss.
        ItemStack item = new ItemStack(Material.STONE) {
            @Override
            @SuppressWarnings("removal")
            public Material getType() {
                return Material.LEGACY_STONE;
            }
        };
        assertFalse(XMaterial.matchXMaterial(item.getType().name()).isPresent());
        FactionsPlayerListener listener = new FactionsPlayerListener();
        for (Material target : new Material[]{Material.CHEST, Material.STONE}) {
            block.setType(target);
            PlayerInteractEvent denied = new PlayerInteractEvent(outsider, Action.RIGHT_CLICK_BLOCK,
                    item, block, BlockFace.UP);
            listener.onPlayerInteract(denied);
            assertEquals(Event.Result.DENY, denied.useInteractedBlock(), target.name());

            PlayerInteractEvent allowed = new PlayerInteractEvent(leader, Action.RIGHT_CLICK_BLOCK,
                    item, block, BlockFace.UP);
            listener.onPlayerInteract(allowed);
            assertEquals(Event.Result.ALLOW, allowed.useInteractedBlock(), target.name());
        }
    }

    @Test
    void friendlyFireIsBlockedAndEnemyDamageIsAllowedOutsideSpawnProtection() {
        PlayerMock teammate = player("Bob");
        member(teammate).setFaction(faction, false);
        PlayerMock enemy = player("Eve", Permission.CREATE);
        create(enemy, "Glacier");
        advance(Duration.ofMinutes(5));
        assertTrue(damageCancelled(teammate));
        assertFalse(damageCancelled(enemy));
    }

    private boolean damageCancelled(PlayerMock attacker) {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(attacker, leader, DamageCause.ENTITY_ATTACK, 1);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void factionChatIsPrivateExceptForExplicitlyEnabledSpyMode() {
        PlayerMock teammate = player("Bob");
        member(teammate).setFaction(faction, false);
        PlayerMock staff = player("Staff", Permission.CHATSPY);
        dispatch(leader, "chat f");
        assertEquals(FactionChatMode.FACTION, member(leader).getChatMode());
        messages(staff);
        sendFactionChat("Private message");
        assertTrue(messages(teammate).contains("Private message"));
        assertEquals("", messages(staff));
        dispatch(staff, "chatspy on");
        sendFactionChat("Second message");
        assertTrue(messages(staff).contains("Second message"));
        dispatch(staff, "chatspy off");
        sendFactionChat("Third message");
        assertFalse(messages(staff).contains("Third message"));
        dispatch(leader, "chat p");
        assertEquals(FactionChatMode.PUBLIC, member(leader).getChatMode());
        boolean ignoring = member(leader).isIgnoreAllianceChat();
        dispatch(leader, "tac");
        assertEquals(!ignoring, member(leader).isIgnoreAllianceChat());
    }

    @Test
    void factionFormatOwnsTheSenderColorEvenWithADifferentMemberTag() {
        ChatColor original = Conf.colorMember;
        try {
            Conf.colorMember = ChatColor.BLUE;
            dispatch(leader, "chat f");
            messages(leader);
            sendFactionChat("Private message");
            String line = leader.nextMessage();
            assertTrue(line.contains("Alice"), line);
            assertEquals(ChatColor.GREEN.toString(), ChatColor.getLastColors(line.substring(0, line.indexOf("Alice"))));
        } finally {
            Conf.colorMember = original;
        }
    }

    @Test
    void moderatorChatChecksRolesOnEntryAndDelivery() {
        PlayerMock teammate = player("Bob", Permission.CHAT);
        member(teammate).setFaction(faction, false);
        dispatch(teammate, "chat f");
        dispatch(teammate, "chat m");
        assertEquals(FactionChatMode.FACTION, member(teammate).getChatMode());

        dispatch(leader, "chat m");
        assertEquals(FactionChatMode.MOD, member(leader).getChatMode());
        sendFactionChat("Officers only");
        assertFalse(messages(teammate).contains("Officers only"));
        member(teammate).setRole(Role.MODERATOR);
        sendFactionChat("Officers again");
        assertTrue(messages(teammate).contains("Officers again"));
    }

    private void sendFactionChat(String text) {
        AsyncPlayerChatEvent event = new AsyncPlayerChatEvent(false, leader, text,
                new HashSet<>(server.getOnlinePlayers()));
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled(), "Faction chat must not reach public chat");
    }

    @Test
    void ignoredPlayersCanBeRemovedFromTheIgnoreList() {
        PlayerMock viewer = player("Bob", Permission.IGNORE, Permission.UNIGNORE);
        member(viewer).setFaction(faction, false);
        String id = member(leader).getId();
        leader.disconnect();
        dispatch(viewer, "ignore Alice");
        assertTrue(member(viewer).isIgnored(id));
        dispatch(viewer, "unignore Alice");
        assertFalse(member(viewer).isIgnored(id));
    }

    @ParameterizedTest(name = "/f {0} toggles only the sender's setting")
    @CsvSource({"login, LOGIN_MONITOR", "spawner, SPAWNER_MONITOR", "tt, CLAIM_CHANGES"})
    void notificationPreferencesArePerPlayer(String command, FactionSettings preference) {
        FPlayer teammate = member(player("Bob"));
        teammate.setFaction(faction, false);
        boolean initial = member(leader).getSetting(preference);
        boolean other = teammate.getSetting(preference);
        dispatch(leader, command);
        assertEquals(!initial, member(leader).getSetting(preference));
        assertEquals(other, teammate.getSetting(preference));
        dispatch(leader, command);
        assertEquals(initial, member(leader).getSetting(preference));
    }

    @Test
    void mapAndChunkDisplayCanBeToggledIndependently() {
        dispatch(leader, "mapheight 10");
        assertEquals(10, member(leader).getMapHeight());
        dispatch(leader, "map on");
        assertTrue(member(leader).isMapAutoUpdating());
        dispatch(leader, "seechunk");
        assertTrue(messages(leader).contains("outlines are now enabled"));
        dispatch(leader, "map off");
        assertFalse(member(leader).isMapAutoUpdating());
        dispatch(leader, "sc");
        assertTrue(messages(leader).contains("outlines are now disabled"));
    }

    @Test
    void focusAndStealthCanBeCleared() {
        player("Bob");
        dispatch(leader, "focus Bob");
        assertEquals("Bob", faction.getFocused());
        dispatch(leader, "ninja");
        assertTrue(member(leader).isStealthEnabled());
        dispatch(leader, "focus Bob");
        assertNull(faction.getFocused());
        dispatch(leader, "stealth");
        assertFalse(member(leader).isStealthEnabled());
    }

    @Test
    void rulesPreserveMultipleWordsAndUseOneBasedRemoval() {
        dispatch(leader, "rules add Respect members");
        dispatch(leader, "rules add Share supplies");
        assertEquals(2, faction.getRulesMap().size());
        assertEquals("Respect members", faction.getRule(0).trim());
        dispatch(leader, "rules remove 1");
        assertEquals(1, faction.getRulesMap().size());
        dispatch(leader, "rules clear");
        assertTrue(faction.getRulesMap().isEmpty());
    }

    @Test
    void chestContentsSurviveClosingAndReopening() {
        dispatch(leader, "chest");
        leader.getOpenInventory().getTopInventory().setItem(0, new ItemStack(Material.APPLE, 4));
        leader.closeInventory();
        dispatch(leader, "chest");
        assertEquals(new ItemStack(Material.APPLE, 4), leader.getOpenInventory().getTopInventory().getItem(0));
    }
}
