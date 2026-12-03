package com.massivecraft.factions.message;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Objects;

public final class MessageDispatcher {

    private static final Provider DEFAULT_PROVIDER = new LegacyProvider();
    private static Provider provider = DEFAULT_PROVIDER;

    private MessageDispatcher() {}

    public static void install(Provider provider) {
        MessageDispatcher.provider = Objects.requireNonNull(provider, "provider");
    }

    public static void reset() {
        provider = DEFAULT_PROVIDER;
    }

    public static String plain(String message, Refactor... placeholders) {
        return provider.plain(message, placeholders);
    }

    public static void send(CommandSender sender, String message, Refactor... placeholders) {
        if (sender == null) return;
        provider.send(sender, message, placeholders);
    }

    public static void send(CommandSender sender, AtlasMessage message) {
        if (sender == null || message == null) return;
        provider.send(sender, message);
    }

    public interface Provider {

        String plain(String message, Refactor... placeholders);

        void send(CommandSender sender, String message, Refactor... placeholders);

        void send(CommandSender sender, AtlasMessage message);
    }

    private static final class LegacyProvider implements Provider {

        @Override
        public String plain(String message, Refactor... placeholders) {
            return ChatColor.stripColor(format(message, placeholders));
        }

        @Override
        public void send(CommandSender sender, String message, Refactor... placeholders) {
            sender.sendMessage(format(message, placeholders));
        }

        @Override
        public void send(CommandSender sender, AtlasMessage message) {
            sender.sendMessage(message.toLegacyText());
        }

        private String format(String message, Refactor... placeholders) {
            String formatted = message == null ? "" : message;

            if (placeholders != null) {
                for (Refactor placeholder : placeholders) {
                    if (placeholder == null) continue;
                    formatted = formatted.replace(placeholder.getPlaceholder(), placeholder.getReplace());
                }
            }

            return ChatColor.translateAlternateColorCodes('&', formatted);
        }
    }
}
