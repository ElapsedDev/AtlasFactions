package com.massivecraft.factions.gateway;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Role;

import java.util.HashMap;
import java.util.Map;

final class GatewaySnapshot {

    private GatewaySnapshot() {
    }

    // The numeric ID alone can be reused on restart. Leadership changes also invalidate issued keys.
    static String reference(Faction faction) {
        if (faction == null || !faction.isNormal()) return null;
        FPlayer leader = faction.getFPlayerLeader();
        if (leader == null || leader.isAlt() || leader.getRole() != Role.LEADER || leader.getFaction() != faction) {
            return null;
        }
        return reference(faction, leader.getId());
    }

    static String reference(Faction faction, String leaderId) {
        return faction.getId() + ":" + faction.getFoundedDate() + ":" + leaderId;
    }

    static Faction resolve(String reference) {
        int separator = reference.indexOf(':');
        if (separator < 1) return null;
        Faction faction = Factions.getInstance().getFactionById(reference.substring(0, separator));
        return reference.equals(reference(faction)) ? faction : null;
    }

    static Map<String, Object> capture(String ref, boolean locked) {
        Faction faction = resolve(ref);
        if (!(faction instanceof MemoryFaction)) return null;
        AtlasConfig config = AtlasConfig.getInstance();
        long now = GameTime.millis();
        Map<String, Object> data = new HashMap<>();
        data.put("time", now);
        data.put("tag", faction.getTag());
        data.put("open", faction.getOpen());
        data.put("description", faction.getDescription());
        data.put("points", faction.getPoints());
        data.put("members", faction.getSize());
        data.put("shield", faction.isShieldActive());
        data.put("raiding", faction.isRaidTimerActive());
        CheckSettings settings = config.getChecks();
        if (settings.isEnabled()) {
            DefenseChecks checks = ((MemoryFaction) faction).getDefenseChecks();
            for (CheckType type : CheckType.values()) {
                if (!type.rules(settings).isEnabled()) continue;
                boolean paused = locked || type.paused(faction, settings, config.getFaction().isGrace());
                DefenseChecks.Status status = checks.preview(type, type.rules(settings), paused, now);
                Map<String, Object> check = new HashMap<>();
                check.put("paused", paused);
                check.put("remainingMs", status.getRemaining());
                if (status.getLast() != null) check.put("lastCheck", status.getLast().getTime());
                data.put(type.getCommand(), check);
            }
        }
        if (config.getPlugin().isGatewayActivity() && config.getActivity().isEnabled()) {
            Map<String, Object> members = new HashMap<>();
            for (FPlayer member : faction.getFPlayers()) {
                if (member.isAlt() || member.getFaction() != faction) continue;
                members.put(member.getId(), MemberActivity.snapshot(faction, member.getId(), ActivityPeriod.SEASON, now));
            }
            data.put("contributions", members);
        }
        return data;
    }
}
