package com.massivecraft.factions.commands;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.structure.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandFeedbackTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE);
        faction = create(leader, "Ember");
        leader.setOp(true);
        messages(leader);
    }

    @ParameterizedTest(name = "/f {0} opens {1}")
    @CsvSource({
            "menu, DASHBOARD",
            "activity, ACTIVITY",
            "playtime, ACTIVITY",
            "contributions, CONTRIBUTIONS",
            "check, CHECK",
            "checks, CHECK_HISTORY",
            "checks top, CHECK_RANKINGS",
            "defense, DEFENSE",
            "alerts, ALERTS",
            "alerts settings, ALERT_SETTINGS",
            "settings, FACTION_SETTINGS",
            "perm, PERMISSION",
            "roster list, FACTION_ROSTER",
            "shop, FACTION_SHOP",
            "upgrades, FACTION_UPGRADE",
            "warp, FACTION_WARPS",
            "vault, VAULT_MAIN",
            "tnt menu, TNTFILL",
            "logs, AUDIT_LOG_PANEL",
            "logs CLAIM, AUDIT_LOGS",
            "invsee Alice, INVENTORY_SEE",
            "particle, FLY_PARTICLES",
            "shield, SHIELDS",
            "raidclaim, RAID_CLAIMS",
            "rcontrol, RAID_CONTROL",
            "corners, CORNER",
            "mission, MISSION",
            "disband, CONFIRM_DENY"
    })
    void opensTheExpectedInventory(String command, MenuType expected) {
        dispatch(leader, command);
        Menu menu = Menu.getMenu(leader);
        assertNotNull(menu, () -> messages(leader));
        assertEquals(expected, menu.getType());
        assertEquals(menu.getInventory(), leader.getOpenInventory().getTopInventory());
    }

    @Test
    void strikeHistoryOpensAfterTheFirstStrike() {
        dispatch(leader, "strikes info");
        assertTrue(messages(leader).contains("has no strikes"));
        dispatch(leader, "strikes give Ember Missed check");
        assertEquals(1, faction.getStrikes().size());
        dispatch(leader, "strikes info");
        assertEquals(MenuType.STRIKES, Menu.getMenu(leader).getType());
    }

    @ParameterizedTest(name = "/f {0} shows {1}")
    @CsvSource({
            "version, AtlasFactions",
            "health, Overall",
            "help, /f",
            "list, Ember",
            "show Ember, Ember",
            "status, Alice",
            "power, Maxpower",
            "lowpower, power under",
            "near, nearby",
            "coords, coords are",
            "showclaims, claims",
            "showinvites, pending invites",
            "banlist, bans for Ember",
            "raid, do not have any raids",
            "raidinfo Ember, Grace Status",
            "top, ranked",
            "ptop, ranked",
            "drain all, no money to drain",
            "alt, Help for command",
            "roster, Help for command",
            "strikes, Help for command",
            "money, Help for command",
            "points, Help for command",
            "exp, Help for command",
            "tnt, Help for command",
            "wand, Help for command",
            "money balance, $123",
            "tnt balance, 234 TNT",
            "exp balance, 345 EXP",
            "points balance, 456 points"
    })
    void reportsFactionState(String command, String expected) {
        faction.depositMoney(123);
        faction.depositTNT(234);
        faction.depositExp(345);
        faction.addPoints(456);
        dispatch(leader, command);
        String reply = messages(leader);
        assertTrue(reply.contains(expected), () -> "Received " + reply);
    }

    @Test
    void disablingTheShopAtRuntimeStopsNewMenus() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.faction-shop", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "shop");
        assertTrue(messages(leader).contains("currently disabled"));
        assertNull(Menu.getMenu(leader));
    }

    @Test
    void announcementsReachMembersAndStayOutOfPublicChat() {
        PlayerMock teammate = player("Bob");
        member(teammate).setFaction(faction, false);
        PlayerMock outsider = player("Casey");
        messages(teammate);
        messages(outsider);
        dispatch(leader, "ann Meet at home");
        assertTrue(messages(teammate).contains("Meet at home"));
        assertEquals("", messages(outsider));
    }
}
