package com.massivecraft.factions.modules.checks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.objects.ChunkCoordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CheckType {
    WALLS("walls", ActivityMetric.WALL_CHECKS),
    BUFFERS("buffers", ActivityMetric.BUFFER_CHECKS);

    private final String command;
    private final ActivityMetric metric;

    public CheckSettings.Rules rules(CheckSettings settings) {
        return this == WALLS ? settings.getWalls() : settings.getBuffers();
    }

    public boolean paused(Faction faction, CheckSettings settings, boolean grace) {
        CheckSettings.Rules rules = rules(settings);
        Region base = faction.getBaseRegion();
        return !settings.isEnabled() || !rules.isEnabled()
                || (rules.isPauseDuringGrace() && grace)
                || (rules.isPauseDuringShield() && faction.isShieldActive())
                || (rules.isRequireLocation() && (base == null || base.isEmpty()));
    }

    public boolean accepts(Faction faction, FLocation location, CheckSettings settings) {
        if (!rules(settings).isRequireLocation()) return true;
        Region base = faction.getBaseRegion();
        Board board = Board.getInstance();
        if (base == null || board.getFactionAt(location) != faction) return false;
        if (this == WALLS) return base.isInside(location);
        if (base.isInside(location)) return false;

        // Only inspect the selected base chunks. A nearby stale claim cannot validate a buffer.
        int radius = settings.getBufferRadius();
        for (ChunkCoordinates claim : base.snapshotClaims()) {
            if (!location.getWorldName().equals(claim.getWorld())) continue;
            if (Math.abs(location.getX() - claim.getX()) > radius
                    || Math.abs(location.getZ() - claim.getZ()) > radius) continue;
            FLocation candidate = new FLocation(claim.getWorld(), claim.getX(), claim.getZ());
            if (board.getFactionAt(candidate) == faction && base == faction.getBaseRegion()
                    && base.isInside(claim)) return true;
        }
        return false;
    }
}
