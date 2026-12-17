package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.structure.FactionStrikeInfo;
import com.massivecraft.factions.structure.Permission;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PointClearRegressionTest extends GameplayTest {

    @Test
    void clearingPointsPreservesStrikes() {
        Faction faction = create(player("Alice", Permission.CREATE), "River");
        PlayerMock staff = player("Staff", Permission.MANAGE_POINTS);
        faction.addPoints(14);
        FactionStrikeInfo strike = new FactionStrikeInfo(staff, faction, "Late roster");
        faction.addStrike(strike);
        dispatch(staff, "points clear River");
        assertAll(
                () -> assertEquals(0, faction.getPoints(), "points after clear"),
                () -> assertEquals(1, faction.getStrikes().size(), "strikes after clear"),
                () -> assertTrue(faction.getStrikes().contains(strike)));
        dispatch(staff, "point cl River");
        assertEquals(0, faction.getPoints());
        assertTrue(faction.getStrikes().contains(strike));
    }
}
