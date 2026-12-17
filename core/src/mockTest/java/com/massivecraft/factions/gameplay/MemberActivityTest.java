package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.listeners.FactionsBlockListener;
import com.massivecraft.factions.listeners.FactionsEntityListener;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberActivityTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.ACTIVITY);
        faction = create(leader, "Ember");
    }

    @Test
    void missionCreditStaysWithTheFactionThatAcceptedIt() {
        PlayerMock bob = player("Bob");
        FPlayer player = member(bob);
        player.setFaction(faction, false);
        Faction other = Factions.getInstance().createFaction();
        Mission mission = new Mission(MissionType.EXP_GAINED, 10, Collections.emptyList(), "transfer") {
            @Override
            public void increment(int amount) {
                super.increment(amount);
                player.setFaction(other, false);
            }
        };
        faction.setMissionType(mission.getType());
        faction.setMissionStatus(mission);
        assertTrue(MissionProgress.contribute(bob, mission.getType(), 3));
        assertEquals(3, mission.getCurrentStatus());
        assertEquals(0, total(player, "missions"));
        player.setFaction(faction, false);
        assertEquals(3, total(player, "missions"));
    }

    @Test
    void assigningAnAltDirectlyExcludesTimeAndEventsUntilReassigned() {
        FPlayer bob = member(player("Bob"));
        bob.setFaction(faction, true);
        advance(Duration.ofMinutes(2));
        MemberActivity.record(bob, ActivityMetric.KILLS, 1);
        assertEquals(0, total(bob, "playtime"));
        assertEquals(0, total(bob, "kills"));
        assertTrue(bob.isAlt());
        assertTrue(faction.getAltPlayers().contains(bob));
        bob.setFaction(faction, false);
        assertFalse(bob.isAlt());
        assertFalse(faction.getAltPlayers().contains(bob));
        assertTrue(faction.getFPlayers().contains(bob));
        advance(Duration.ofMinutes(1));
        assertEquals(60000, total(bob, "playtime"));
    }

    @Test
    void changingAltStatusInPlaceMovesTheRosterAndPausesTheSession() {
        FPlayer bob = member(player("Bob"));
        bob.setFaction(faction, false);
        advance(Duration.ofMinutes(1));
        bob.setAlt(true);
        advance(Duration.ofMinutes(2));
        assertEquals(60000, total(bob, "playtime"));
        assertFalse(faction.getFPlayers().contains(bob));
        assertTrue(faction.getAltPlayers().contains(bob));
        bob.setAlt(false);
        advance(Duration.ofMinutes(1));
        assertEquals(120000, total(bob, "playtime"));
        assertTrue(faction.getFPlayers().contains(bob));
        assertFalse(faction.getAltPlayers().contains(bob));
    }

    @Test
    void sessionsCountOnlyTimeOnlineInThatFactionAcrossSavesAndTransfers() {
        PlayerMock bob = player("Bob");
        advance(Duration.ofMinutes(2));
        FPlayer player = member(bob);
        player.setFaction(faction, false);
        advance(Duration.ofMinutes(3));
        Factions.getInstance().save();
        assertEquals(180000, total(player, "playtime"));
        assertEquals(180000, total(player, "playtime"));
        advance(Duration.ofMinutes(1));
        assertTrue(bob.disconnect());
        advance(Duration.ofHours(2));
        assertEquals(240000, total(player, "playtime"));
        dispatch(leader, "activity");
        assertTrue(Menu.getMenu(leader).getInventory().getItem(1).getItemMeta().getLore().get(0).contains("2 Hr"));
        assertTrue(bob.reconnect());
        advance(Duration.ofMinutes(1));
        player.setFaction(Factions.getInstance().createFaction(), false);
        assertEquals(0, total(player, "playtime"));
        advance(Duration.ofMinutes(8));
        assertEquals(480000, total(player, "playtime"));
        player.resetFactionData();
        advance(Duration.ofMinutes(1));
        player.setFaction(faction, false);
        assertEquals(300000, total(player, "playtime"));
    }

    @Test
    void sundaySessionRollsAtLocalMondayMidnightAndANewSeasonClearsEveryPeriod() {
        setting("time-zone", "America/Phoenix");
        advance(Duration.ofDays(4).plusHours(18).plusMinutes(59));
        FPlayer member = member(leader);
        MemberActivity.record(member, ActivityMetric.KILLS, 1);
        advance(Duration.ofMinutes(2));
        MemberActivity.record(member, ActivityMetric.KILLS, 2);
        for (ActivityPeriod period : new ActivityPeriod[] {ActivityPeriod.DAILY, ActivityPeriod.WEEKLY}) {
            assertEquals(60000, amount(member, period, "playtime"));
            assertEquals(2, amount(member, period, "kills"));
        }
        assertEquals(3, total(member, "kills"));
        assertEquals(Duration.ofDays(4).plusHours(19).plusMinutes(1).toMillis(), total(member, "playtime"));
        setting("season", "map-two");
        for (ActivityPeriod period : ActivityPeriod.values()) {
            assertEquals(0, amount(member, period, "kills"));
            assertEquals(0, amount(member, period, "playtime"));
        }
    }

    @Test
    void trackingSwitchPausesOnlineTimeAndRejectsEventsUntilReenabled() {
        advance(Duration.ofMinutes(1));
        setting("enabled", false);
        dispatch(leader, "playtime");
        assertNull(Menu.getMenu(leader));
        advance(Duration.ofMinutes(10));
        MemberActivity.record(member(leader), ActivityMetric.KILLS, 3);
        setting("enabled", true);
        advance(Duration.ofMinutes(2));
        assertEquals(180000, total(member(leader), "playtime"));
        assertEquals(0, total(member(leader), "kills"));
    }

    @Test
    void altTrackingAndRequiredRolesReloadWithoutRestartingSessions() {
        PlayerMock bob = player("Bob", Permission.CONTRIBUTIONS);
        FPlayer alt = member(bob);
        alt.setAlt(true);
        alt.setFaction(faction, true);
        alt.setRole(Role.NORMAL);
        advance(Duration.ofMinutes(4));
        setting("include-alts", true);
        setting("contributions-role", "normal");
        advance(Duration.ofMinutes(1));
        dispatch(bob, "contributions");
        assertNotNull(Menu.getMenu(bob));
        assertEquals(60000, total(alt, "playtime"));
        assertEquals(300000, total(member(leader), "playtime"));
        setting("contributions-role", "not-a-role");
        assertEquals(Role.NORMAL, plugin.getBaseCommand().cmdContributions.requirements.role);
        setting("contributions-role", "leader");
        Menu.getMenu(bob).menuUpdate().run();
        assertNull(Menu.getMenu(bob));
        dispatch(bob, "contributions");
        assertNull(Menu.getMenu(bob));
    }

    @Test
    void onlyAcceptedSpawnerPlacementsInOwnClaimsCount() {
        Block block = leader.getLocation().getBlock();
        block.setType(Material.SPAWNER);
        FactionsBlockListener listener = new FactionsBlockListener();
        BlockPlaceEvent placement = new BlockPlaceEvent(block, block.getState(), block,
                new ItemStack(Material.SPAWNER), leader, true);
        listener.onSpawnerPlaced(placement);
        Board.getInstance().setFactionAt(faction, new FLocation(block.getLocation()));
        placement.setCancelled(true);
        listener.onSpawnerPlaced(placement);
        assertEquals(0, total(member(leader), "spawners"));
        placement.setCancelled(false);
        listener.onSpawnerPlaced(placement);
        assertEquals(1, total(member(leader), "spawners"));
    }

    @Test
    void playerKillsAndUnassistedDeathsAreSeparate() {
        PlayerMock victim = player("Bob");
        member(victim).setFaction(Factions.getInstance().createFaction(), false);
        FactionsEntityListener listener = new FactionsEntityListener();
        victim.setKiller(leader);
        PlayerDeathEvent death = new PlayerDeathEvent(victim, DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(), 0, "death");
        listener.onMemberDeath(death);
        victim.setKiller(null);
        listener.onMemberDeath(death);
        assertEquals(1, total(member(leader), "kills"));
        assertEquals(2, total(member(victim), "deaths"));
        assertEquals(0, total(member(victim), "kills"));
    }

    private void setting(String path, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "member-stats." + path, value);
        AtlasConfig.getInstance().reload();
    }

    private long total(FPlayer member, String metric) {
        return amount(member, ActivityPeriod.SEASON, metric);
    }

    private long amount(FPlayer member, ActivityPeriod period, String metric) {
        return MemberActivity.snapshot(member, period, GameTime.millis())
                .getOrDefault(metric, BigDecimal.ZERO).longValueExact();
    }
}
