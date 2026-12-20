package com.massivecraft.factions.gateway;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.structure.Permission;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecruitmentGatewayTest extends GameplayTest {

    @Test
    void regularInviteRemovesOnlyTheInvitingTeamsInboxCount() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.gateway", true);
        AtlasConfig.getInstance().reload();
        PlayerMock first = player("River", Permission.CREATE, Permission.RECRUIT, Permission.RECRUIT_MANAGE, Permission.INVITE);
        PlayerMock second = player("Mountain", Permission.CREATE, Permission.RECRUIT, Permission.RECRUIT_MANAGE, Permission.INVITE);
        String grove = GatewaySnapshot.reference(create(first, "Grove"));
        String ridge = GatewaySnapshot.reference(create(second, "Ridge"));
        for (PlayerMock leader : List.of(first, second)) {
            dispatch(leader, "recruit edit role PvPer");
            dispatch(leader, "recruit open");
        }
        PlayerMock guest = player("Builder", Permission.APPLY);
        dispatch(guest, "apply Grove PvPer | Daily");
        advance(Duration.ofMinutes(2));
        dispatch(guest, "apply Ridge PvPer | Daily");
        dispatch(first, "invite Builder");
        assertEquals(1, pending(grove));
        dispatch(first, "roster add Builder");
        dispatch(first, "invite Builder");
        assertEquals(0, pending(grove));
        assertEquals(1, pending(ridge));
    }

    private int pending(String ref) {
        return new Gson().toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject()
                .getAsJsonObject("applications").get("pending").getAsInt();
    }

    @Test
    void sharesOnlyPublishedChoicesAndAggregateCountsForTheLinkedTeam() {
        PlayerMock leader = player("River", Permission.CREATE, Permission.RECRUIT, Permission.RECRUIT_MANAGE,
                Permission.INVITE, Permission.APPLICATIONS);
        Faction team = create(leader, "Grove");
        PlayerMock guest = player("SecretName", Permission.APPLY);
        dispatch(leader, "recruit edit role PvPer");
        dispatch(leader, "recruit edit about Confidential");
        dispatch(leader, "recruit open");
        dispatch(guest, "apply Grove SecretAnswer | Daily");
        dispatch(leader, "applications note SecretName SecretNote");
        String ref = GatewaySnapshot.reference(team);
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("recruitment"));
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("applications"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.gateway", true);
        AtlasConfig.getInstance().reload();
        Gson gson = new Gson();
        JsonObject state = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertTrue(state.getAsJsonObject("recruitment").get("listed").getAsBoolean());
        assertEquals(1, state.getAsJsonObject("applications").get("pending").getAsInt());
        for (String secret : List.of("SecretName", "SecretNote", "SecretAnswer", "Confidential", guest.getUniqueId().toString())) {
            assertFalse(state.toString().contains(secret));
        }
        dispatch(leader, "applications shortlist SecretName");
        state = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertEquals(1, state.getAsJsonObject("applications").get("shortlisted").getAsInt());
        assertEquals(0, state.getAsJsonObject("applications").get("pending").getAsInt());
        advance(Duration.ofHours(72));
        state = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertFalse(state.getAsJsonObject("recruitment").has("roles"));
        assertEquals(0, state.getAsJsonObject("applications").get("shortlisted").getAsInt());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.applications", false);
        AtlasConfig.getInstance().reload();
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("applications"));
    }
}
