package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.util.TickWorkDistributor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class FlyParticles implements Runnable {

    private static final int UPDATE_PARTITIONS = 5;
    private static final int RECONCILE_INTERVAL_TICKS = 20 * 60;

    private final TickWorkDistributor<UUID> players;
    private final CompatibilityAdapter compatibility;

    private int ticksUntilReconcile;

    public FlyParticles() {
        this.players = new TickWorkDistributor<>(UPDATE_PARTITIONS);
        this.compatibility = Compatibility.get();
        this.ticksUntilReconcile = RECONCILE_INTERVAL_TICKS;

        reconcilePlayers();
    }

    @Override
    public void run() {
        if (--ticksUntilReconcile <= 0) {
            reconcilePlayers();
            ticksUntilReconcile = RECONCILE_INTERVAL_TICKS;
        }

        for (UUID playerId : players.nextBatch()) {
            Player player = Bukkit.getPlayer(playerId);

            if (player == null) continue;

            FactionsPlugin.getInstance().getTaskScheduler().runForEntity(
                    "fly-particles-prepare-" + playerId,
                    player,
                    () -> update(player)
            );
        }
    }

    public synchronized void addPlayer(Player player) {
        if (player != null) players.add(player.getUniqueId());
    }

    public synchronized void removePlayer(Player player) {
        if (player != null) players.remove(player.getUniqueId());
    }

    synchronized void reconcilePlayers() {
        Set<UUID> onlinePlayers = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            onlinePlayers.add(player.getUniqueId());
            players.add(player.getUniqueId());
        }

        for (UUID playerId : players.snapshot()) {
            if (!onlinePlayers.contains(playerId)) players.remove(playerId);
        }
    }

    synchronized int getTrackedPlayerCount() {
        return players.size();
    }

    public synchronized void clear() {
        players.clear();
    }

    private void update(Player player) {
        if (!player.isOnline()) return;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        if (!fPlayer.isFlyParticleEnabled()) return;

        Location location = player.getLocation().clone();

        if (player.isFlying()) {
            location.add(new Vector(0, -0.2, 0));
        } else {
            location.add(new Vector(0, 2, 0));
        }

        Color color = fPlayer.getFlyParticle();
        List<Player> recipients = new ArrayList<>(player.getWorld().getPlayers());
        ParticleRequest request = new ParticleRequest(location, color, recipients);

        AsyncExecutor.runPacket("fly-particles-" + player.getUniqueId(), () ->
                compatibility.sendColoredDust(
                    request.recipients,
                    request.location,
                    request.color.getRed(),
                    request.color.getGreen(),
                    request.color.getBlue(),
                    25
            )
        );
    }

    private static final class ParticleRequest {

        private final Location location;
        private final Color color;
        private final List<Player> recipients;

        private ParticleRequest(Location location, Color color, List<Player> recipients) {
            this.location = location;
            this.color = color;
            this.recipients = recipients;
        }
    }
}
