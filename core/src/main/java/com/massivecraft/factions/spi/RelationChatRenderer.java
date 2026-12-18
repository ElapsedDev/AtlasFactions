package com.massivecraft.factions.spi;

import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.function.Function;

/** Optional Bukkit service for public messages needing rich, viewer-specific delivery. */
@FunctionalInterface
public interface RelationChatRenderer {

    /**
     * Called on the chat event thread at HIGHEST. Return false for normal Atlas delivery.
     * A true result leaves the audience on the event for the provider to handle after filtering.
     * Respect cancellation. Resolve each viewer's format on the server thread while Atlas is active.
     */
    boolean defer(AsyncPlayerChatEvent event, Function<Player, String> formatForViewer);
}
