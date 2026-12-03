package com.massivecraft.factions.tag;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.util.MiscUtil;
import lombok.Getter;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

enum FancyTag implements Tag {

    ALLIES_LIST("{allies-list}"),
    ONLINE_LIST("{online-list}"),
    ENEMIES_LIST("{enemies-list}"),
    TRUCES_LIST("{truces-list}"),
    OFFLINE_LIST("{offline-list}"),
    ALTS("{alts}");

    private static final int MESSAGE_JSON_LIMIT = 25000;
    private static final FancyTag[] VALUES = values();

    @Getter
    private final String tag;

    FancyTag(String tag) {
        this.tag = tag;
    }

    static boolean anyMatch(String text) {
        return getMatch(text) != null;
    }

    static List<AtlasMessage> parse(String text, Faction faction, FPlayer viewer) {
        FancyTag match = getMatch(text);
        if (match == null || faction == null) {
            return null;
        }
        return match.resolve(faction, viewer, text.replace(match.tag, ""));
    }

    private static FancyTag getMatch(String text) {
        for (FancyTag tag : VALUES) {
            if (tag.foundInString(text)) {
                return tag;
            }
        }
        return null;
    }

    private List<AtlasMessage> resolve(Faction faction, FPlayer viewer, String prefix) {
        switch (this) {
            case ALLIES_LIST:
                return relationList(prefix, faction, viewer, Relation.ALLY);
            case ENEMIES_LIST:
                return relationList(prefix, faction, viewer, Relation.ENEMY);
            case TRUCES_LIST:
                return relationList(prefix, faction, viewer, Relation.TRUCE);
            case ONLINE_LIST:
                return onlineList(prefix, faction, viewer);
            case OFFLINE_LIST:
                return offlineList(prefix, faction, viewer);
            case ALTS:
                return altList(prefix, faction);
            default:
                throw new IllegalStateException("Unsupported fancy tag " + this);
        }
    }

    private static List<AtlasMessage> relationList(
            String prefix,
            Faction faction,
            FPlayer viewer,
            Relation relation
    ) {
        List<AtlasMessage> messages = new ArrayList<>();
        AtlasMessage current = prefix(prefix);
        boolean first = true;

        for (Faction otherFaction : Factions.getInstance().getAllFactions()) {
            if (otherFaction == faction || otherFaction.getRelationTo(faction) != relation) {
                continue;
            }

            String name = otherFaction.getTag(viewer);
            current.then(first ? name : ", " + name);
            current.tooltip(factionTooltip(otherFaction, viewer)).color(relationColor(viewer, otherFaction));
            first = false;
            if (isFull(current)) {
                messages.add(current);
                current = new AtlasMessage("");
            }
        }

        messages.add(current);
        return emptyWhenMinimal(messages, first);
    }

    private static List<AtlasMessage> onlineList(String prefix, Faction faction, FPlayer viewer) {
        List<AtlasMessage> messages = new ArrayList<>();
        AtlasMessage current = prefix(prefix);
        boolean first = true;

        for (FPlayer player : MiscUtil.rankOrder(faction.getFPlayersWhereOnline(true, viewer))) {
            String name = player.getNameAndTitle();
            current.then(first ? name : ", " + name);
            current.tooltip(playerTooltip(player)).color(relationColor(viewer, player));
            first = false;
            if (isFull(current)) {
                messages.add(current);
                current = new AtlasMessage("");
            }
        }

        messages.add(current);
        return emptyWhenMinimal(messages, first);
    }

    private static List<AtlasMessage> offlineList(String prefix, Faction faction, FPlayer viewer) {
        List<AtlasMessage> messages = new ArrayList<>();
        AtlasMessage current = prefix(prefix);
        boolean first = true;

        for (FPlayer player : MiscUtil.rankOrder(faction.getFPlayers())) {
            if (player.isOnline() && canSee(viewer, player)) {
                continue;
            }

            String name = player.getNameAndTitle();
            current.then(first ? name : ", " + name);
            current.tooltip(playerTooltip(player)).color(relationColor(viewer, player));
            first = false;
            if (isFull(current)) {
                messages.add(current);
                current = new AtlasMessage("");
            }
        }

        messages.add(current);
        return emptyWhenMinimal(messages, first);
    }

    private static List<AtlasMessage> altList(String prefix, Faction faction) {
        List<AtlasMessage> messages = new ArrayList<>();
        AtlasMessage current = prefix(prefix);
        boolean first = true;

        for (FPlayer player : faction.getAltPlayers()) {
            String name = player.getName();
            current.then(first ? name : ", " + name);
            current.tooltip(playerTooltip(player)).color(player.isOnline() ? ChatColor.GREEN : ChatColor.RED);
            first = false;
            if (isFull(current)) {
                messages.add(current);
                current = new AtlasMessage("");
            }
        }

        messages.add(current);
        return emptyWhenMinimal(messages, first);
    }

    private static AtlasMessage prefix(String prefix) {
        return FactionsPlugin.getInstance().getTextUtil().parseFancy(prefix);
    }

    private static List<AtlasMessage> emptyWhenMinimal(List<AtlasMessage> messages, boolean empty) {
        return empty && TagResolver.isMinimalShow() ? null : messages;
    }

    private static boolean isFull(AtlasMessage message) {
        return message.toJSONString().length() > MESSAGE_JSON_LIMIT;
    }

    private static boolean canSee(FPlayer viewer, FPlayer target) {
        if (viewer == null) return true;

        Player viewerPlayer = viewer.getPlayer();
        if (viewerPlayer == null) return true;

        Player targetPlayer = target.getPlayer();
        return targetPlayer == null || viewerPlayer.canSee(targetPlayer);
    }

    private static ChatColor relationColor(FPlayer viewer, Faction faction) {
        return viewer == null ? Relation.NEUTRAL.getColor() : viewer.getColorTo(faction);
    }

    private static ChatColor relationColor(FPlayer viewer, FPlayer player) {
        return viewer == null ? Relation.NEUTRAL.getColor() : viewer.getColorTo(player);
    }

    private static List<String> factionTooltip(Faction faction, FPlayer viewer) {
        return tooltip(
                AtlasConfig.getInstance().getFaction().getFactionTooltip(),
                line -> TagResolver.parsePlain(faction, viewer, line)
        );
    }

    private static List<String> playerTooltip(FPlayer player) {
        return tooltip(
                AtlasConfig.getInstance().getFaction().getPlayerTooltip(),
                line -> TagResolver.parsePlain(player, line)
        );
    }

    private static List<String> tooltip(List<String> configuredLines, TooltipResolver resolver) {
        List<String> lines = new ArrayList<>();
        for (String line : configuredLines) {
            String parsed = resolver.resolve(line);
            if (parsed != null) {
                lines.add(ChatColor.translateAlternateColorCodes('&', parsed));
            }
        }
        return lines;
    }

    @FunctionalInterface
    private interface TooltipResolver {

        String resolve(String line);
    }
}
