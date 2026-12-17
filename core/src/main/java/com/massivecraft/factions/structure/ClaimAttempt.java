package com.massivecraft.factions.structure;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.event.LandClaimEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.relation.Relation;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

@RequiredArgsConstructor
public final class ClaimAttempt {

    private final FPlayer player;
    private final Faction faction;
    private final FLocation location;

    public boolean claim(boolean notifyFailure, boolean announce) {
        return claim(notifyFailure, announce, null, this::canClaim);
    }

    private boolean canClaim() {
        Player online = player.getPlayer();
        return online != null && (online.isOp() || player.canClaimForFaction(faction));
    }

    public boolean claimRaid(RaidClaim raid, BooleanSupplier stillAllowed) {
        if (!faction.getId().equals(raid.getFactionId())) return false;
        return claim(true, true, raid, stillAllowed);
    }

    private boolean claim(boolean notifyFailure, boolean announce, RaidClaim raid, BooleanSupplier stillAllowed) {
        if (!stillAllowed.getAsBoolean()) return false;
        Board board = Board.getInstance();
        Faction previous = board.getFactionAt(location);
        if (raid != null && previous == faction) return false;
        if (faction.getLandRounded() >= faction.getPowerRounded()) return false;
        if (!player.canClaimForFactionAtLocation(faction, location, notifyFailure)) return false;
        if (faction.doesLocationHaveOwnersSet(location) && !faction.isPlayerInOwnerList(player, location)) {
            TL.GENERIC_FPERM_OWNER_NOPERMISSION.send(player, new Refactor("<action>", "claim"));
            return false;
        }

        LandClaimEvent event = new LandClaimEvent(location, faction, player);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;
        // Reading power may trigger regeneration events. Keep callbacks outside the board lock.
        int power = faction.getPowerRounded();
        boolean overclaim = previous.isNormal() && faction.isNormal() && !player.isAdminBypassing();
        int defenderPower = overclaim ? previous.getPowerRounded() : 0;

        // Listeners can change ownership or consume the last slot. Commit both maps together
        // with respect to other regions and autosave, without holding the board during events.
        synchronized (board) {
            if (board.getFactionAt(location) != previous || !stillAllowed.getAsBoolean()) return false;
            int land = faction.getLandRounded();
            if (land >= power) return false;
            if (faction.isNormal() && !player.isAdminBypassing() && Conf.claimedLandsMax > 0
                    && land >= Conf.claimedLandsMax) return false;
            if (overclaim && (previous.getLandRounded() <= defenderPower
                    || !AtlasConfig.getInstance().getFaction().isOverclaimAllowed()
                    || previous.getRelationTo(faction).isAtLeast(Relation.TRUCE)
                    || !board.isBorderLocation(location))) return false;
            if (raid != null && raid.isExpired(GameTime.millis())) return false;
            board.setFactionAt(faction, location);
            if (raid != null) board.setRaidClaim(location, raid);
        }

        if (announce) {
            Set<FPlayer> recipients = new HashSet<>(faction.getFPlayersWhereOnline(true));
            recipients.add(player);
            for (FPlayer recipient : recipients) {
                TL.CLAIM_CLAIMED.send(recipient, new Refactor("<player>", player.describeTo(recipient, true)),
                        new Refactor("<faction>", faction.describeTo(recipient)),
                        new Refactor("<claim-owner>", previous.describeTo(recipient)));
            }
        }
        return true;
    }
}
