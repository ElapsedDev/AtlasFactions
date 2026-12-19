package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.structure.FactionValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitiveRankingMockTest {

    private ServerMock server;
    private Faction first;
    private Faction second;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        MockBukkit.load(FactionsPlugin.class);
        first = Factions.getInstance().createFaction();
        first.setTag("Red");
        second = Factions.getInstance().createFaction();
        second.setTag("Blue");
    }

    @AfterEach
    void tearDown() {
        ValueData.remove(first.getId());
        ValueData.remove(second.getId());
        ValueData.setPosition(1, null);
        ValueData.setPosition(2, null);
        MockBukkit.unmock();
    }

    @Test
    void equalScoresUseFactionIdsAndEachSortCalculatesOncePerEntry() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, FactionValue> values = new LinkedHashMap<>();
        for (Faction faction : Arrays.asList(second, first)) {
            values.put(faction.getId(), new FactionValue(faction) {
                @Override
                public long calculate() {
                    calls.incrementAndGet();
                    return 500L;
                }

                @Override
                public long calculatePotential() {
                    calls.incrementAndGet();
                    return 750L;
                }
            });
        }
        assertEquals(first.getId(), CmdFtop.sort(values).getFirst().getId());
        assertEquals(first.getId(), CmdPTop.sort(values).getFirst().getId());
        assertEquals(4, calls.get());
    }

    @Test
    void achievementsRequireAnOutrightVerifiedLeader() {
        measured(first, 5);
        measured(second, 5);
        assertNull(FactionRanking.verifiedLeader());
        FactionValue runnerUp = measured(second, 4);
        assertEquals(first, FactionRanking.verifiedLeader());
        runnerUp.setScanIncomplete(true);
        assertNull(FactionRanking.verifiedLeader());
    }

    @Test
    void currentPositionsFollowRenamesAndForgetDisbandedFactions() {
        measured(first, 5);
        measured(second, 2);
        FactionRanking ranking = new FactionRanking();
        ranking.run();
        assertEquals("Red", ValueData.getPosition(1));
        assertEquals("Blue", ValueData.getPosition(2));
        second.setTag("Green");
        Factions.getInstance().removeFaction(first.getId());
        ranking.run();
        assertEquals("Green", ValueData.getPosition(1));
        assertNull(ValueData.getPosition(2));
    }

    @Test
    void reloadMakesTheLastScoreProvisionalUntilMeasuredAgain() {
        PlayerMock player = server.addPlayer("Reader");
        FPlayers.getInstance().getByPlayer(player).setFaction(first, false);
        ClipPlaceholderAPIManager placeholders = new ClipPlaceholderAPIManager();
        FactionValue value = measured(first, 5);
        ConfigurationTestFiles.set(FactionsPlugin.getInstance(), "factions.yml", "factiontop-settings.block-values.BEDROCK", 0);
        AtlasConfig.getInstance().reload();

        assertFalse(value.isVerified());
        assertEquals(500, FactionRanking.score(value, false));
        assertEquals("false", placeholders.onRequest(player, "faction_value_verified"));
        assertEquals("500", placeholders.onRequest(player, "faction_value_total"));
        assertTrue(measured(first, 5).isVerified());
        assertEquals("0", placeholders.onRequest(player, "faction_value_total"));
    }

    @Test
    void scheduledRankingsAnnounceOneCurrentOvertake() {
        PlayerMock spectator = server.addPlayer("Spectator");
        measured(first, 5);
        FactionValue blue = measured(second, 2);
        server.getScheduler().performTicks(21);
        messages(spectator);
        blue.mergeBlockValue("BEDROCK", 5);
        server.getScheduler().performTicks(40);
        assertEquals(1, messages(spectator).split("has taken over", -1).length - 1);
    }

    @Test
    void potentialOnlyLeadDoesNotAnnounceACurrentTakeover() {
        PlayerMock spectator = server.addPlayer("Spectator");
        measured(first, 5);
        AtomicInteger potential = new AtomicInteger(200);
        FactionValue blue = new FactionValue(second) {
            @Override
            public long calculatePotential() {
                return potential.get();
            }
        };
        blue.setLastCheckTimeStamp(System.currentTimeMillis());
        ValueData.put(second.getId(), blue);
        server.getScheduler().performTicks(21);
        messages(spectator);
        potential.set(700);
        server.getScheduler().performTicks(40);
        assertEquals(second.getId(), FactionRanking.entries(true).get(0).getId());
        assertEquals("Red", ValueData.getPosition(1));
        assertFalse(messages(spectator).contains("has taken over"));
    }

    @Test
    void onlyVerifiedOvertakesAnnounceAndRenamesUseTheCurrentTag() {
        PlayerMock spectator = server.addPlayer("Spectator");
        FactionRanking ranking = new FactionRanking();
        FactionValue red = measured(first, 5);
        FactionValue blue = measured(second, 2);
        ranking.run();
        first.setTag("Orange");
        ranking.run();
        assertFalse(messages(spectator).contains("has taken over"));
        blue.mergeBlockValue("BEDROCK", 5);
        ranking.run();
        String announcement = messages(spectator);
        assertTrue(announcement.contains("Blue"));
        assertTrue(announcement.contains("Orange"));
        assertTrue(announcement.contains("200"));

        red.setScanIncomplete(true);
        blue.setBlockValue(new LinkedHashMap<>());
        ranking.run();
        assertFalse(messages(spectator).contains("has taken over"));
        Factions.getInstance().removeFaction(first.getId());
        ranking.run();
        assertFalse(messages(spectator).contains("has taken over"));
    }

    private String messages(PlayerMock player) {
        StringBuilder messages = new StringBuilder();
        String line;
        while ((line = player.nextMessage()) != null) messages.append(line);
        return messages.toString();
    }

    @Test
    void incompleteScansKeepTheLastMeasuredScoreAndExposeVerificationStatus() {
        PlayerMock player = server.addPlayer("Reader");
        FPlayers.getInstance().getByPlayer(player).setFaction(first, false);
        ClipPlaceholderAPIManager placeholders = new ClipPlaceholderAPIManager();
        FactionValue value = measured(first, 5);
        assertEquals("true", placeholders.onRequest(player, "faction_value_verified"));
        value.setScanIncomplete(true);
        value.mergeBlockValue("BEDROCK", 3);
        assertEquals(500, FactionRanking.score(value, false));
        assertFalse(FactionRanking.status(value).isEmpty());
        assertEquals("false", placeholders.onRequest(player, "faction_value_verified"));
        assertEquals("500", placeholders.onRequest(player, "faction_value_total"));
        ValueData.put(second.getId(), new FactionValue(second));
        assertEquals(1, FactionRanking.entries(false).size());

        ValueData.save(true);
        ValueData.load();
        assertEquals("false", placeholders.onRequest(player, "faction_value_verified"));
        assertEquals("500", placeholders.onRequest(player, "faction_value_total"));
        assertTrue(FactionRanking.entries(false).get(0).getValue().isScanIncomplete());
    }

    private FactionValue measured(Faction faction, int count) {
        FactionValue value = new FactionValue(faction);
        value.mergeBlockValue("BEDROCK", count);
        value.setLastCheckTimeStamp(System.currentTimeMillis());
        value.setLastCheckValue(value.calculate());
        ValueData.put(faction.getId(), value);
        return value;
    }
}
