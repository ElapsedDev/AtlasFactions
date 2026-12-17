package com.massivecraft.factions.tag;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.message.TL;
import lombok.Getter;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;

import java.util.UUID;
import java.util.function.Function;

enum PlayerTag implements Tag {

    PLAYER_GROUP("{group}", PlayerTag::primaryGroup),
    LAST_SEEN("{lastSeen}", player -> {
        long elapsed = GameTime.millis() - player.getLastLoginTime();
        String humanized = DurationFormatUtils.formatDurationWords(elapsed, true, true)
                + TL.COMMAND_STATUS_AGOSUFFIX;
        if (player.isOnline()) {
            return ChatColor.GREEN + TL.COMMAND_STATUS_ONLINE.toString();
        }
        return (elapsed < 432000000 ? ChatColor.YELLOW : ChatColor.RED) + humanized;
    }),
    PLAYER_BALANCE("{balance}", player -> EconomyHook.getInstance().getFriendlyBalance(player)),
    PLAYER_POWER("{player-power}", player -> String.valueOf(player.getPowerRounded())),
    PLAYER_MAXPOWER("{player-maxpower}", player -> String.valueOf(player.getPowerMaxRounded())),
    PLAYER_KILLS("{player-kills}", player -> String.valueOf(player.getKills())),
    PLAYER_DEATHS("{player-deaths}", player -> String.valueOf(player.getDeaths())),
    PLAYER_NAME("{name}", FPlayer::getName);

    private static final PlayerTag[] VALUES = values();

    @Getter
    private final String tag;
    private final Function<FPlayer, String> resolver;

    PlayerTag(String tag, Function<FPlayer, String> resolver) {
        this.tag = tag;
        this.resolver = resolver;
    }

    static String parse(String text, FPlayer player) {
        if (text == null) {
            return null;
        }
        if (player == null) {
            return containsAny(text) ? null : text;
        }
        for (PlayerTag tag : VALUES) {
            text = tag.replace(text, player);
            if (text == null) {
                return null;
            }
        }
        return text;
    }

    private String replace(String text, FPlayer player) {
        if (!foundInString(text)) {
            return text;
        }
        String result = resolver.apply(player);
        return result == null ? null : text.replace(tag, result);
    }

    private static boolean containsAny(String text) {
        for (PlayerTag tag : VALUES) {
            if (tag.foundInString(text)) {
                return true;
            }
        }
        return false;
    }

    private static String primaryGroup(FPlayer player) {
        try {
            return PermissionHook.getInstance().getPrimaryGroup(
                    Bukkit.getOfflinePlayer(UUID.fromString(player.getId()))
            );
        } catch (IllegalArgumentException ignored) {
            return "";
        }
    }
}
