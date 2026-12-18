package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.event.FPlayerEnteredFactionEvent;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.util.VisualizeUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PositionCheckUpdate implements Runnable {

    private final FactionsPlugin plugin;
    private final NavigationUpdate navigation = new NavigationUpdate();
    private final Map<UUID, Long> mapUpdateTimes = new ConcurrentHashMap<>();
    private final Map<UUID, Location> cachedLocations = new ConcurrentHashMap<>();

    public PositionCheckUpdate() {
        this.plugin = FactionsPlugin.getInstance();
    }

    @Override
    public void run() {
        PositionSettings settings = new PositionSettings();
        TaskScheduler scheduler = plugin.getTaskScheduler();

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();

            scheduler.runForEntity(
                    "position-check-" + playerId,
                    player,
                    () -> update(player, playerId, settings)
            );
        }
    }

    private void update(Player player, UUID playerId, PositionSettings settings) {
        Location current = player.getLocation();
        navigation.update(player, current);
        Location previous = cachedLocations.get(playerId);

        if (previous == null) {
            cachedLocations.put(playerId, current);
            return;
        }

        refreshPosition(player, previous, current, settings);
        cachedLocations.put(playerId, current);
    }

    public void refreshPosition(Player player, Location oldLocation, Location newLocation) {
        refreshPosition(player, oldLocation, newLocation, new PositionSettings());
    }

    public void restoreCompass(Player player) {
        navigation.restore(player);
    }

    public void shutdownNavigation() {
        TaskScheduler scheduler = plugin.getTaskScheduler();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (navigation.tracking(player) && scheduler.isOwnedByCurrentThread(player)) navigation.restore(player);
        }
    }

    public void clearPlayer(UUID playerId) {
        if (playerId == null) return;

        navigation.forget(playerId);
        mapUpdateTimes.remove(playerId);
        cachedLocations.remove(playerId);
        VisualizeUtil.clearPlayer(playerId);
    }

    public void clearAll() {
        mapUpdateTimes.clear();
        cachedLocations.clear();
        VisualizeUtil.clearAll();
    }

    int getTrackedPlayerCount() {
        return cachedLocations.size();
    }

    private void refreshPosition(Player player, Location oldLocation, Location newLocation,
                                 PositionSettings settings) {
        boolean changedWorld = !Objects.equals(oldLocation.getWorld(), newLocation.getWorld());
        boolean changedBlock = changedWorld
                || oldLocation.getBlockX() != newLocation.getBlockX()
                || oldLocation.getBlockY() != newLocation.getBlockY()
                || oldLocation.getBlockZ() != newLocation.getBlockZ();

        if (!changedBlock) return;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        VisualizeUtil.clear(player);
        if (fPlayer.isWarmingUp()) {
            fPlayer.clearWarmup();
            TL.WARMUPS_CANCELLED.send(fPlayer);
        }

        if (!changedWorld
                && oldLocation.getBlockX() >> 4 == newLocation.getBlockX() >> 4
                && oldLocation.getBlockZ() >> 4 == newLocation.getBlockZ() >> 4
        ) return;

        FLocation from = fPlayer.getLastStoodAt();
        FLocation to = new FLocation(newLocation);

        if (from.equals(to)) return;

        fPlayer.setLastStoodAt(to);

        Board board = Board.getInstance();
        Faction factionFrom = board.getFactionAt(from);
        Faction factionTo = board.getFactionAt(to);
        boolean changedFaction = hasChangedFaction(factionFrom.getId(), factionTo.getId());

        if (fPlayer.isMapAutoUpdating()) {
            UUID playerId = player.getUniqueId();
            long currentTime = GameTime.millis();
            Long nextUpdate = mapUpdateTimes.get(playerId);

            if (nextUpdate != null && nextUpdate > currentTime) {
                if (settings.exploitLogging) {
                    TL.print(Level.WARNING, "<player> tried to show a faction map too soon and triggered exploit blocker.", new Refactor("<player>", player.getName()));
                }
            } else {
                fPlayer.sendMessage(board.getMap(fPlayer, to, newLocation.getYaw()));
                mapUpdateTimes.put(playerId, currentTime + settings.mapCooldown);
            }
        } else {
            Faction playerFaction = fPlayer.getFaction();
            boolean ownsDestination = Objects.equals(playerFaction.getId(), factionTo.getId());

            if (changedFaction) {
                if (settings.sendFactionChangeMessage) fPlayer.sendFactionHereMessage(factionFrom);

                if (settings.ownedAreasEnabled && settings.ownedMessageOnBorder && ownsDestination) {
                    String ownersTo = playerFaction.getOwnerListString(to);
                    if (!ownersTo.isEmpty()) {
                        TL.GENERIC_OWNERS.send(fPlayer, new Refactor("<owners>", ownersTo));
                    }
                }
            } else if (settings.ownedAreasEnabled
                    && settings.ownedMessageInsideTerritory
                    && ownsDestination
                    && !playerFaction.isWilderness()) {
                String ownersFrom = playerFaction.getOwnerListString(from);
                String ownersTo = playerFaction.getOwnerListString(to);

                if (settings.ownedMessageByChunk || !ownersFrom.equals(ownersTo)) {
                    if (!ownersTo.isEmpty()) {
                        TL.GENERIC_OWNERS.send(fPlayer, new Refactor("<owners>", ownersTo));
                    } else if (!TL.GENERIC_PUBLICLAND.toString().isEmpty()) {
                        TL.GENERIC_PUBLICLAND.send(fPlayer);
                    }
                }
            }
        }

        if (changedFaction) {
            plugin.getServer().getPluginManager().callEvent(new FPlayerEnteredFactionEvent(factionTo, factionFrom, fPlayer));

            if (settings.titleEnabled
                    && fPlayer.getSetting(SettingsMenu.FactionSettings.CLAIM_CHANGES)) {
                String color = factionTo.getColorTo(fPlayer).toString();
                Refactor faction = new Refactor("<faction>", color + factionTo.getTag());
                Refactor description = new Refactor("<description>", color + factionTo.getDescription());

                String title = AdvancedMessage.legacyString(
                        settings.title,
                        faction,
                        description
                );
                String subTitle = AdvancedMessage.legacyString(
                        settings.subTitle,
                        faction,
                        description
                );
                player.sendTitle(title, subTitle);
            }

            Faction autoClaim = fPlayer.getAutoClaimFor();

            if (autoClaim != null) {
                if (fPlayer.canClaimForFaction(autoClaim)) {
                    fPlayer.attemptClaim(autoClaim, newLocation, true);
                } else {
                    fPlayer.setAutoClaimFor(null);
                    TL.COMMAND_CLAIM_AUTO_DISABLED.send(player);
                }
            } else if (fPlayer.isAutoSafeClaimEnabled()) {
                if (!Permission.MANAGE_SAFE_ZONE.has(player)) {
                    fPlayer.setIsAutoSafeClaimEnabled(false);
                } else if (!board.getFactionAt(to).isSafeZone()) {
                    board.setFactionAt(Factions.getInstance().getSafeZone(), to);
                    TL.PLAYER_SAFEAUTO.send(fPlayer);
                }
            } else if (fPlayer.isAutoWarClaimEnabled()) {
                if (!Permission.MANAGE_WAR_ZONE.has(player)) {
                    fPlayer.setIsAutoWarClaimEnabled(false);
                } else if (!board.getFactionAt(to).isWarZone()) {
                    board.setFactionAt(Factions.getInstance().getWarZone(), to);
                    TL.PLAYER_WARAUTO.send(fPlayer);
                }
            }
        }
    }

    private static final class PositionSettings {

        private final long mapCooldown;
        private final boolean exploitLogging;
        private final boolean sendFactionChangeMessage;
        private final boolean ownedAreasEnabled;
        private final boolean ownedMessageOnBorder;
        private final boolean ownedMessageInsideTerritory;
        private final boolean ownedMessageByChunk;
        private final boolean titleEnabled;
        private final String title;
        private final String subTitle;

        private PositionSettings() {
            FactionSettings faction = AtlasConfig.getInstance().getFaction();

            this.mapCooldown = faction.getMapCooldown();
            this.exploitLogging = faction.isExploitLogging();
            this.sendFactionChangeMessage = Conf.sendFactionChangeMessage;
            this.ownedAreasEnabled = Conf.ownedAreasEnabled;
            this.ownedMessageOnBorder = Conf.ownedMessageOnBorder;
            this.ownedMessageInsideTerritory = Conf.ownedMessageInsideTerritory;
            this.ownedMessageByChunk = Conf.ownedMessageByChunk;
            this.titleEnabled = faction.isTitleBarEnabled();
            this.title = faction.getFactionLandTitle();
            this.subTitle = faction.getFactionLandSubtitle();
        }
    }

    static boolean hasChangedFaction(String previousFactionId, String currentFactionId) {
        return !Objects.equals(previousFactionId, currentFactionId);
    }
}
