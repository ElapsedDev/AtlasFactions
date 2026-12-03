package com.massivecraft.factions.message;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class AtlasMessage {

    private final List<MessagePart> parts = new ArrayList<>();
    private String json;

    public AtlasMessage() {
        this("");
    }

    public AtlasMessage(String text) {
        parts.add(new MessagePart(text));
    }

    public AtlasMessage text(String text) {
        latest().text = text == null ? "" : text;
        changed();
        return this;
    }

    public AtlasMessage then(String text) {
        parts.add(new MessagePart(text));
        changed();
        return this;
    }

    public AtlasMessage then() {
        return then("");
    }

    public AtlasMessage color(ChatColor color) {
        if (color == null || !color.isColor()) {
            throw new IllegalArgumentException("A message color is required");
        }

        latest().color = color;
        changed();
        return this;
    }

    public AtlasMessage style(ChatColor... styles) {
        if (styles == null) return this;

        for (ChatColor style : styles) {
            if (style == null || !style.isFormat()) {
                throw new IllegalArgumentException("Only message formatting styles are supported");
            }
            latest().styles.add(style);
        }

        changed();
        return this;
    }

    public AtlasMessage command(String command) {
        return click(ClickEvent.Action.RUN_COMMAND, command);
    }

    public AtlasMessage suggest(String command) {
        return click(ClickEvent.Action.SUGGEST_COMMAND, command);
    }

    public AtlasMessage link(String url) {
        return click(ClickEvent.Action.OPEN_URL, url);
    }

    public AtlasMessage insert(String insertion) {
        latest().insertion = insertion;
        changed();
        return this;
    }

    public AtlasMessage tooltip(String text) {
        return formattedTooltip(new AtlasMessage(text));
    }

    public AtlasMessage tooltip(String... lines) {
        if (lines == null) return tooltip("");

        StringBuilder tooltip = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) tooltip.append('\n');
            tooltip.append(lines[i] == null ? "" : lines[i]);
        }
        return tooltip(tooltip.toString());
    }

    public AtlasMessage tooltip(Iterable<String> lines) {
        if (lines == null) return tooltip("");

        StringBuilder tooltip = new StringBuilder();
        boolean first = true;
        for (String line : lines) {
            if (!first) tooltip.append('\n');
            tooltip.append(line == null ? "" : line);
            first = false;
        }
        return tooltip(tooltip.toString());
    }

    public AtlasMessage formattedTooltip(AtlasMessage message) {
        latest().tooltip = message;
        changed();
        return this;
    }

    public String toJSONString() {
        if (json == null) json = ComponentSerializer.toString(toComponents());
        return json;
    }

    public String toLegacyText() {
        StringBuilder text = new StringBuilder();

        for (MessagePart part : parts) {
            if (part.color != null) text.append(part.color);
            for (ChatColor style : part.styles) text.append(style);
            text.append(part.text);
        }

        return text.toString();
    }

    public void send(Player player) {
        MessageDispatcher.send(player, this);
    }

    public void send(CommandSender sender) {
        MessageDispatcher.send(sender, this);
    }

    public void send(Iterable<? extends CommandSender> senders) {
        if (senders == null) return;
        for (CommandSender sender : senders) send(sender);
    }

    BaseComponent[] toComponents() {
        List<BaseComponent> components = new ArrayList<>();

        for (MessagePart part : parts) {
            BaseComponent[] rendered = TextComponent.fromLegacyText(part.text);
            if (rendered.length == 0) rendered = new BaseComponent[]{new TextComponent("")};

            for (BaseComponent component : rendered) {
                apply(part, component);
                components.add(component);
            }
        }

        return components.toArray(new BaseComponent[components.size()]);
    }

    private AtlasMessage click(ClickEvent.Action action, String value) {
        latest().clickAction = action;
        latest().clickValue = value;
        changed();
        return this;
    }

    private void apply(MessagePart part, BaseComponent component) {
        if (part.color != null) {
            component.setColor(net.md_5.bungee.api.ChatColor.getByChar(part.color.getChar()));
        }

        for (ChatColor style : part.styles) {
            switch (style) {
                case BOLD:
                    component.setBold(true);
                    break;
                case ITALIC:
                    component.setItalic(true);
                    break;
                case UNDERLINE:
                    component.setUnderlined(true);
                    break;
                case STRIKETHROUGH:
                    component.setStrikethrough(true);
                    break;
                case MAGIC:
                    component.setObfuscated(true);
                    break;
                default:
                    break;
            }
        }

        if (part.clickAction != null && part.clickValue != null) {
            component.setClickEvent(new ClickEvent(part.clickAction, part.clickValue));
        }
        if (part.tooltip != null) {
            component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, part.tooltip.toComponents()));
        }
        if (part.insertion != null) component.setInsertion(part.insertion);
    }

    private MessagePart latest() {
        return parts.get(parts.size() - 1);
    }

    private void changed() {
        json = null;
    }

    private static final class MessagePart {

        private String text;
        private ChatColor color;
        private final Set<ChatColor> styles = EnumSet.noneOf(ChatColor.class);
        private ClickEvent.Action clickAction;
        private String clickValue;
        private String insertion;
        private AtlasMessage tooltip;

        private MessagePart(String text) {
            this.text = text == null ? "" : text;
        }
    }
}
