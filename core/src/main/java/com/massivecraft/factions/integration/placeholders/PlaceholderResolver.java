package com.massivecraft.factions.integration.placeholders;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public interface PlaceholderResolver {

    String getIdentifier();

    String getAuthor();

    String getVersion();

    String resolve(OfflinePlayer player, String placeholder);

    String resolveRelational(Player first, Player second, String placeholder);
}
