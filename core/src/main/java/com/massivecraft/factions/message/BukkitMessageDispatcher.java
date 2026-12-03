package com.massivecraft.factions.message;

import com.massivecraft.factions.spi.TaskScheduler;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

public final class BukkitMessageDispatcher implements MessageDispatcher.Provider {

    private static final AtomicBoolean RICH_MESSAGE_FAILURE_LOGGED = new AtomicBoolean();

    private final TaskScheduler scheduler;

    public BukkitMessageDispatcher(TaskScheduler scheduler) {
        if (scheduler == null) throw new NullPointerException("scheduler");
        this.scheduler = scheduler;
    }

    @Override
    public String plain(String message, Refactor... placeholders) {
        return AdvancedMessage.plain(message, placeholders);
    }

    @Override
    public void send(CommandSender sender, String message, Refactor... placeholders) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            String formatted = AdvancedMessage.legacyString(message, placeholders);

            if (scheduler.isOwnedByCurrentThread(player)) {
                player.sendMessage(formatted);
            } else {
                scheduler.runForEntity(
                        "message-" + player.getUniqueId(),
                        player,
                        () -> player.sendMessage(formatted)
                );
            }
            return;
        }

        sender.sendMessage(AdvancedMessage.plain(message, placeholders));
    }

    @Override
    public void send(CommandSender sender, AtlasMessage message) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(message.toLegacyText());
            return;
        }

        Player player = (Player) sender;
        BaseComponent[] components = message.toComponents();
        String fallback = message.toLegacyText();
        Runnable delivery = () -> sendToPlayer(player, components, fallback);

        if (scheduler.isOwnedByCurrentThread(player)) {
            delivery.run();
        } else {
            scheduler.runForEntity(
                    "message-" + player.getUniqueId(),
                    player,
                    delivery
            );
        }
    }

    private void sendToPlayer(Player player, BaseComponent[] components, String fallback) {
        try {
            player.spigot().sendMessage(components);
        } catch (RuntimeException | LinkageError exception) {
            player.sendMessage(fallback);

            if (RICH_MESSAGE_FAILURE_LOGGED.compareAndSet(false, true)) {
                Bukkit.getLogger().log(
                        Level.WARNING,
                        "Rich message delivery failed; AtlasFactions is using legacy text instead.",
                        exception
                );
            }
        }
    }
}
