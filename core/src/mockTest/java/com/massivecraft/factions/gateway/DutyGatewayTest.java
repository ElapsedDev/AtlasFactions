package com.massivecraft.factions.gateway;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.structure.Permission;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DutyGatewayTest extends GameplayTest {

    @Test
    void dutySharingIsOptInAndOnlyIncludesLinkedFactionTotals() {
        PlayerMock leader = player("Ada", Permission.CREATE, Permission.TASKS, Permission.TASKS_MANAGE);
        Faction team = create(leader, "Ember");
        PlayerMock member = player("PrivateName", Permission.ATTENDANCE, Permission.TASKS);
        member(member).setFaction(team, false);
        String ref = GatewaySnapshot.reference(team);
        dispatch(leader, "tasks group privategroup PrivateName");
        dispatch(leader, "tasks event @privategroup 0 2 PrivateLocation");
        dispatch(leader, "tasks assign PrivateName 5 normal PrivateAssignment");
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("tasks"));
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("attendance"));

        ConfigurationTestFiles.set(plugin, "factions.yml", "duties.gateway", true);
        AtlasConfig.getInstance().reload();
        dispatch(member, "attendance checkin 1");
        dispatch(member, "tasks submit 2");
        Map<String, Object> snapshot = GatewaySnapshot.capture(ref, false);
        assertEquals(Map.of("open", 0, "review", 1, "scheduled", 0), snapshot.get("tasks"));
        Map<?, ?> totals = (Map<?, ?>) snapshot.get("attendance");
        assertEquals(6, totals.size());
        assertEquals(1, totals.get("attended"));
        assertFalse(snapshot.toString().toLowerCase(java.util.Locale.ROOT).contains("private"));
        assertFalse(totals.toString().contains(member.getUniqueId().toString()));
        dispatch(leader, "tasks approve 2");
        advance(Duration.ofMinutes(10));
        totals = (Map<?, ?>) GatewaySnapshot.capture(ref, false).get("attendance");
        assertEquals(100, totals.get("completionRate"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "duties.attendance", false);
        AtlasConfig.getInstance().reload();
        snapshot = GatewaySnapshot.capture(ref, false);
        assertTrue(snapshot.containsKey("tasks"));
        assertFalse(snapshot.containsKey("attendance"));
    }
}
