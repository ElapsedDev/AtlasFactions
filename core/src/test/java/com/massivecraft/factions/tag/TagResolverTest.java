package com.massivecraft.factions.tag;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagResolverTest {

    @Test
    void plainTagsResolveFactionPlayerAndRelationValuesTogether() {
        FPlayer[] player = new FPlayer[1];
        Faction faction = faction(player);
        player[0] = player(faction);

        String parsed = TagResolver.parsePlain(
                faction,
                player[0],
                "{faction}|{description}|{power}/{maxPower}|{members}|{faction-kills}|{peaceful}|{name}|{player-power}"
        );

        assertEquals(ChatColor.RED + "Atlas|Fortified|80/100|1|7|false|ExamplePlayer|18", parsed);
        assertEquals("Atlas", TagResolver.parsePlain(faction, "{faction}"));
    }

    @Test
    void missingRequiredContextSuppressesOnlyLinesThatNeedIt() {
        Faction faction = faction(new FPlayer[1]);

        assertNull(TagResolver.parsePlain(faction, null, "Player: {name}"));
        assertNull(TagResolver.parsePlain(null, null, "Faction: {faction}"));
        assertEquals("unchanged", TagResolver.parsePlain(null, null, "unchanged"));
        assertNull(TagResolver.parsePlain(faction, (String) null));
        assertTrue(TagResolver.parsePlain(faction, (List<String>) null).isEmpty());
    }

    @Test
    void invalidPlayerIdCannotBreakGroupTagRendering() {
        FPlayer[] player = new FPlayer[1];
        Faction faction = faction(player);
        player[0] = player(faction);

        assertEquals("Rank: ", TagResolver.parsePlain(faction, player[0], "Rank: {group}"));
    }

    @Test
    void richTagInventoryIncludesEverySupportedConfiguredList() {
        Set<String> expected = new LinkedHashSet<>(Arrays.asList(
                "{allies-list}",
                "{online-list}",
                "{enemies-list}",
                "{truces-list}",
                "{offline-list}",
                "{alts}"
        ));

        assertEquals(expected, tokens(FancyTag.values()));
        for (String tag : expected) {
            assertTrue(TagResolver.hasFancy("Members: " + tag));
        }
        assertFalse(TagResolver.hasFancy("Members: {online}"));
        assertFalse(TagResolver.hasFancy(null));
    }

    @Test
    void plainTagTokensAreUniqueAcrossCategories() {
        List<Tag> tags = new ArrayList<>();
        tags.addAll(Arrays.asList(FactionTag.values()));
        tags.addAll(Arrays.asList(PlayerTag.values()));
        tags.addAll(Arrays.asList(GeneralTag.values()));

        Set<String> unique = tokens(tags.toArray(new Tag[0]));
        assertEquals(tags.size(), unique.size());
        assertEquals(new HashSet<>(Arrays.asList(
                "{shield}",
                "{strikes}",
                "{x}",
                "{y}",
                "{z}",
                "{chunks}",
                "{warps}",
                "{header}",
                "{power}",
                "{maxPower}",
                "{power-boost}",
                "{leader}",
                "{joining}",
                "{faction}",
                "{faction-relation-color}",
                "{world}",
                "{raidable}",
                "{peaceful}",
                "permanent",
                "{description}",
                "{create-date}",
                "{faction-balance}",
                "{allies}",
                "{enemies}",
                "{truces}",
                "{online}",
                "{offline}",
                "{members}",
                "{faction-kills}",
                "{faction-deaths}",
                "{faction-bancount}",
                "{group}",
                "{lastSeen}",
                "{balance}",
                "{player-power}",
                "{player-maxpower}",
                "{player-kills}",
                "{player-deaths}",
                "{name}",
                "{max-warps}",
                "{max-allies}",
                "{max-enemies}",
                "{max-truces}",
                "{factionless}",
                "{total-online}"
        )), unique);
        assertFalse(unique.contains("{time-left}"));
        assertFalse(unique.contains("{land-value}"));
        assertFalse(unique.contains("{land-refund}"));
    }

    private static Set<String> tokens(Tag[] tags) {
        Set<String> tokens = new LinkedHashSet<>();
        for (Tag tag : tags) {
            tokens.add(tag.getTag());
        }
        return tokens;
    }

    private static Faction faction(FPlayer[] player) {
        return (Faction) Proxy.newProxyInstance(
                TagResolverTest.class.getClassLoader(),
                new Class<?>[]{Faction.class},
                (proxy, method, arguments) -> {
                    switch (method.getName()) {
                        case "getTag":
                            return arguments == null || arguments.length == 0 ? "Atlas" : ChatColor.RED + "Atlas";
                        case "getDescription":
                            return "Fortified";
                        case "getPowerRounded":
                            return 80;
                        case "getPowerMaxRounded":
                            return 100;
                        case "getKills":
                            return 7;
                        case "getFPlayers":
                            return player[0] == null
                                    ? new LinkedHashSet<FPlayer>()
                                    : new LinkedHashSet<>(Collections.singleton(player[0]));
                        case "isWilderness":
                        case "isPeaceful":
                            return false;
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "equals":
                            return proxy == arguments[0];
                        case "toString":
                            return "Faction[Atlas]";
                        default:
                            return defaultValue(method.getReturnType());
                    }
                }
        );
    }

    private static FPlayer player(Faction faction) {
        return (FPlayer) Proxy.newProxyInstance(
                TagResolverTest.class.getClassLoader(),
                new Class<?>[]{FPlayer.class},
                (proxy, method, arguments) -> {
                    switch (method.getName()) {
                        case "getFaction":
                            return faction;
                        case "getName":
                            return "ExamplePlayer";
                        case "getId":
                            return "not-a-uuid";
                        case "getPowerRounded":
                            return 18;
                        case "getColorTo":
                            return ChatColor.RED;
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "equals":
                            return proxy == arguments[0];
                        case "toString":
                            return "FPlayer[ExamplePlayer]";
                        default:
                            return defaultValue(method.getReturnType());
                    }
                }
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            if (List.class.isAssignableFrom(type)) {
                return new ArrayList<>();
            }
            if (Set.class.isAssignableFrom(type)) {
                return new HashSet<>();
            }
            return null;
        }
        if (type == boolean.class) return false;
        if (type == char.class) return '\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0.0F;
        if (type == double.class) return 0.0D;
        return null;
    }
}
