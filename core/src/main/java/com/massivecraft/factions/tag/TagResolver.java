package com.massivecraft.factions.tag;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.integration.placeholders.PlaceholderHook;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Resolves AtlasFactions' configured {@code {...}} tags.
 */
public final class TagResolver {

    private TagResolver() {}

    /**
     * Resolves faction and server tags without a viewing player.
     *
     * @param faction faction supplying values
     * @param line configured line
     * @return resolved line, or null when the line needs unavailable context
     */
    public static String parsePlain(Faction faction, String line) {
        return GeneralTag.parse(FactionTag.parse(line, faction, null));
    }

    /**
     * Resolves faction and server tags in each configured line.
     *
     * @param faction faction supplying values
     * @param lines configured lines
     * @return resolved lines
     */
    public static List<String> parsePlain(Faction faction, List<String> lines) {
        List<String> parsed = new ArrayList<>();
        if (lines == null) {
            return parsed;
        }
        for (String line : lines) {
            parsed.add(parsePlain(faction, line));
        }
        return parsed;
    }

    /**
     * Resolves player, faction, and server tags from a player context.
     *
     * @param player player supplying values and relation context
     * @param line configured line
     * @return resolved line, or null when the line needs unavailable context
     */
    public static String parsePlain(FPlayer player, String line) {
        return player == null ? parsePlain((Faction) null, null, line) : parsePlain(player.getFaction(), player, line);
    }

    /**
     * Resolves player, faction, and server tags with an explicit faction and viewer.
     *
     * @param faction faction supplying values
     * @param viewer player supplying player values and relation context
     * @param line configured line
     * @return resolved line, or null when minimal output suppresses the line
     */
    public static String parsePlain(Faction faction, FPlayer viewer, String line) {
        return GeneralTag.parse(PlayerTag.parse(FactionTag.parse(line, faction, viewer), viewer));
    }

    /**
     * Resolves player, faction, and server tags in each configured line.
     *
     * @param faction faction supplying values
     * @param viewer player supplying player values and relation context
     * @param lines configured lines
     * @return resolved lines
     */
    public static List<String> parsePlain(Faction faction, FPlayer viewer, List<String> lines) {
        List<String> parsed = new ArrayList<>();
        if (lines == null) {
            return parsed;
        }
        for (String line : lines) {
            parsed.add(parsePlain(faction, viewer, line));
        }
        return parsed;
    }

    /**
     * Resolves one rich list tag into one or more packet-safe chat messages.
     *
     * @param faction faction supplying list values
     * @param viewer viewer supplying visibility and relation context
     * @param line configured line
     * @return rich messages, or null when no rich tag exists or minimal output suppresses the line
     */
    public static List<AtlasMessage> parseFancy(Faction faction, FPlayer viewer, String line) {
        return FancyTag.parse(line, faction, viewer);
    }

    /**
     * Passes a resolved line through the selected placeholder integration.
     *
     * @param player Bukkit player used by the integration
     * @param line line to resolve
     * @return placeholder-resolved line
     */
    public static String parsePlaceholders(Player player, String line) {
        if (player == null || line == null) {
            return line;
        }
        return PlaceholderHook.getInstance().replace(player, line);
    }

    /**
     * Checks whether a line contains a rich list tag.
     *
     * @param line line to inspect
     * @return true when a rich list tag is present
     */
    public static boolean hasFancy(String line) {
        return FancyTag.anyMatch(line);
    }

    /**
     * Checks whether a line is the special centered faction header.
     *
     * @param line line to inspect
     * @return true when the header tag is present
     */
    public static boolean hasHeader(String line) {
        return FactionTag.containsHeader(line);
    }

    static boolean isMinimalShow() {
        return AtlasConfig.getInstance().getFaction().isMinimalShow();
    }
}
