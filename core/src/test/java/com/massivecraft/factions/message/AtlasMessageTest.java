package com.massivecraft.factions.message;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AtlasMessageTest {

    @Test
    void buildsInteractiveJsonAndLegacyFallbackFromOneMessage() {
        AtlasMessage message = new AtlasMessage("Invite ")
                .color(ChatColor.GOLD)
                .then("[JOIN]")
                .color(ChatColor.GREEN)
                .tooltip(Arrays.asList("Click to join", "Atlas"))
                .command("/f join Atlas");

        BaseComponent[] components = message.toComponents();
        BaseComponent action = components[components.length - 1];
        StringBuilder tooltip = new StringBuilder();
        for (BaseComponent component : action.getHoverEvent().getValue()) {
            tooltip.append(component.toPlainText());
        }

        assertEquals(ClickEvent.Action.RUN_COMMAND, action.getClickEvent().getAction());
        assertEquals("/f join Atlas", action.getClickEvent().getValue());
        assertEquals("Click to join\nAtlas", tooltip.toString());
        assertEquals(
                ChatColor.GOLD + "Invite " + ChatColor.GREEN + "[JOIN]",
                message.toLegacyText()
        );
    }
}
