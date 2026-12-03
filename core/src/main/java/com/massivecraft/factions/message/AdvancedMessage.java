package com.massivecraft.factions.message;

import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.util.DefaultFontInfo;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared message formatting that is safe to load on every supported Bukkit version.
 * Interactive messages remain available through {@code AtlasMessage}; platform-specific
 * presentation such as action bars is delegated to the selected compatibility adapter.
 */
public final class AdvancedMessage {

    private static final Pattern LEGACY_TAG_PATTERN = Pattern.compile("<([a-zA-Z0-9_]*)>");
    private static final Map<String, String> FORMAT_TAGS = createFormatTags();
    private static volatile Map<String, String> globalTags = new HashMap<>();

    private AdvancedMessage() {}

    public static void setGlobalTags(Map<String, String> tags) {
        globalTags = tags == null ? new HashMap<String, String>() : new HashMap<>(tags);
    }

    public static Map<String, String> getGlobalTags() {
        return new HashMap<>(globalTags);
    }

    public static String legacyString(String template, Refactor... placeholders) {
        return legacyString(template, globalTags, placeholders);
    }

    public static String legacyString(
            String template,
            Map<String, String> tags,
            Refactor... placeholders
    ) {
        String formatted = applyPlaceholders(template, placeholders);
        formatted = replaceLegacyTags(formatted, tags);
        formatted = replaceFormattingTags(formatted);
        formatted = replaceBacktickCodes(formatted);
        return ChatColor.translateAlternateColorCodes('&', formatted);
    }

    public static String plain(String template, Refactor... placeholders) {
        return plain(template, globalTags, placeholders);
    }

    public static String plain(String template, Map<String, String> tags, Refactor... placeholders) {
        String plain = ChatColor.stripColor(legacyString(template, tags, placeholders));
        return plain == null ? "" : plain;
    }

    public static String centered(String template, Refactor... placeholders) {
        return centered(template, globalTags, placeholders);
    }

    public static String centered(
            String template,
            Map<String, String> tags,
            Refactor... placeholders
    ) {
        String message = legacyString(template, tags, placeholders);
        String plain = ChatColor.stripColor(message);
        int messagePixels = 0;

        if (plain != null) {
            for (char character : plain.toCharArray()) {
                messagePixels += DefaultFontInfo.getDefaultFontInfo(character).getLength() + 1;
            }
        }

        int remaining = 154 - (messagePixels / 2);
        int spaceLength = DefaultFontInfo.SPACE.getLength() + 1;
        StringBuilder padding = new StringBuilder();

        while (remaining > 0) {
            padding.append(' ');
            remaining -= spaceLength;
        }

        return padding.append(message).toString();
    }

    public static void broadcastCentered(String template, Refactor... placeholders) {
        Bukkit.broadcastMessage(centered(template, placeholders));
    }

    public static void send(Player player, String template, Refactor... placeholders) {
        if (player != null) player.sendMessage(legacyString(template, placeholders));
    }

    public static void send(
            Player player,
            Map<String, String> tags,
            String template,
            Refactor... placeholders
    ) {
        if (player != null) player.sendMessage(legacyString(template, tags, placeholders));
    }

    public static void actionBar(Player player, String template, Refactor... placeholders) {
        if (player == null || !Compatibility.get().supportsActionBar()) return;

        Compatibility.get().sendActionBar(
                player,
                legacyString(template, placeholders)
        );
    }

    public static List<String> legacyStringList(List<String> lines, Refactor... placeholders) {
        return legacyStringList(lines, globalTags, placeholders);
    }

    public static List<String> legacyStringList(
            List<String> lines,
            Map<String, String> tags,
            Refactor... placeholders
    ) {
        if (lines == null || lines.isEmpty()) return Collections.emptyList();

        List<String> formatted = new ArrayList<>(lines.size());
        for (String line : lines) formatted.add(legacyString(line, tags, placeholders));
        return formatted;
    }

    private static String applyPlaceholders(String value, Refactor... placeholders) {
        String formatted = value == null ? "" : value;
        if (placeholders == null) return formatted;

        for (Refactor placeholder : placeholders) {
            if (placeholder == null) continue;
            formatted = formatted.replace(placeholder.getPlaceholder(), placeholder.getReplace());
        }

        return formatted;
    }

    private static String replaceLegacyTags(String value, Map<String, String> tags) {
        if (value.isEmpty() || tags == null || tags.isEmpty()) return value;

        StringBuffer result = new StringBuffer();
        Matcher matcher = LEGACY_TAG_PATTERN.matcher(value);

        while (matcher.find()) {
            String replacement = tags.get(matcher.group(1));
            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(replacement == null ? matcher.group() : replacement)
            );
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static String replaceFormattingTags(String value) {
        String formatted = value;

        for (Map.Entry<String, String> tag : FORMAT_TAGS.entrySet()) {
            formatted = formatted.replace("<" + tag.getKey() + ">", tag.getValue());
            formatted = formatted.replace("</" + tag.getKey() + ">", "&r");
        }

        return formatted;
    }

    private static String replaceBacktickCodes(String value) {
        return value
                .replace("`e", "")
                .replace("`r", "&c")
                .replace("`R", "&4")
                .replace("`y", "&e")
                .replace("`Y", "&6")
                .replace("`g", "&a")
                .replace("`G", "&2")
                .replace("`a", "&b")
                .replace("`A", "&3")
                .replace("`b", "&9")
                .replace("`B", "&1")
                .replace("`k", "&0")
                .replace("`s", "&7")
                .replace("`S", "&8")
                .replace("`w", "&f");
    }

    private static Map<String, String> createFormatTags() {
        Map<String, String> tags = new HashMap<>();
        tags.put("black", "&0");
        tags.put("dark_blue", "&1");
        tags.put("dark_green", "&2");
        tags.put("dark_aqua", "&3");
        tags.put("dark_red", "&4");
        tags.put("dark_purple", "&5");
        tags.put("gold", "&6");
        tags.put("gray", "&7");
        tags.put("grey", "&7");
        tags.put("dark_gray", "&8");
        tags.put("blue", "&9");
        tags.put("green", "&a");
        tags.put("aqua", "&b");
        tags.put("red", "&c");
        tags.put("light_purple", "&d");
        tags.put("yellow", "&e");
        tags.put("white", "&f");
        tags.put("silver", "&7");
        tags.put("lime", "&a");
        tags.put("rose", "&c");
        tags.put("pink", "&d");
        tags.put("teal", "&3");
        tags.put("bold", "&l");
        tags.put("italic", "&o");
        tags.put("underlined", "&n");
        tags.put("strikethrough", "&m");
        tags.put("reset", "&r");
        return Collections.unmodifiableMap(tags);
    }
}
