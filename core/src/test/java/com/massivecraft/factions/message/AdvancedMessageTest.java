package com.massivecraft.factions.message;

import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdvancedMessageTest {

    @Test
    void formatsStringsListsAndPlainCommandsThroughOneEngine() {
        Map<String, String> tags = Collections.singletonMap("prefix", "&6Atlas");
        Refactor player = new Refactor("<player>", "ExamplePlayer");

        assertEquals(
                ChatColor.GOLD + "Atlas " + ChatColor.GREEN + "Hello ExamplePlayer " + ChatColor.BOLD + "!",
                AdvancedMessage.legacyString("<prefix> &aHello <player> <bold>!", tags, player)
        );

        List<String> formatted = AdvancedMessage.legacyStringList(
                Arrays.asList("&aFirst", "<prefix> <player>"),
                tags,
                player
        );
        assertEquals(Arrays.asList(ChatColor.GREEN + "First", ChatColor.GOLD + "Atlas ExamplePlayer"), formatted);

        assertEquals(
                "/f grant ExamplePlayer",
                AdvancedMessage.plain("&c/f grant <player>", Collections.<String, String>emptyMap(), player)
        );
    }
}
