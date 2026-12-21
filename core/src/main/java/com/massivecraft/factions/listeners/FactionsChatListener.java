package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.spi.RelationChatRenderer;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.WarmUpUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.server.ServiceRegisterEvent;
import org.bukkit.event.server.ServiceUnregisterEvent;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UnknownFormatConversionException;
import java.util.WeakHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FactionsChatListener implements Listener {

    // Only events classified as public before formatting may be mirrored. Atlas can deliver
    // relation-colored chat itself, leaving an empty recipient set for later listeners.
    private final Map<AsyncPlayerChatEvent, Set<Player>> publicChats = Collections.synchronizedMap(new WeakHashMap<>());

    public static void sendServerChat(FPlayer sender, String text) {
        String message = "[Web] " + sender.getName() + ": " + text;
        for (Player player : Bukkit.getOnlinePlayers()) {
            FPlayer recipient = FPlayers.getInstance().getByPlayer(player);
            if (!recipient.isIgnored(sender.getId())) player.sendMessage(message);
        }
    }

    public static void sendFactionChat(FPlayer sender, String text, boolean web) {
        Faction faction = sender.getFaction();
        String name = web ? "[Web] " + sender.getName() : sender.getNameAndTitle();
        String message = String.format(Conf.factionChatFormat, name, text);
        for (FPlayer recipient : faction.getFPlayersWhereOnline(true)) {
            if (!recipient.isIgnored(sender.getId())) TL.message(recipient, message);
        }
        for (FPlayer spy : FPlayers.getInstance().getOnlinePlayers()) {
            if (spy.isSpyingChat() && spy.getFaction() != faction && sender != spy) {
                TL.message(spy, "[FCspy] " + faction.getTag() + ": " + message);
            }
        }
    }

    private static final Logger LOGGER = Logger.getLogger(FactionsChatListener.class.getName());
    private volatile RelationChatRenderer renderer = Bukkit.getServicesManager().load(RelationChatRenderer.class);

    @EventHandler
    public void onRendererRegistered(ServiceRegisterEvent event) {
        if (event.getProvider().getService() == RelationChatRenderer.class) {
            renderer = Bukkit.getServicesManager().load(RelationChatRenderer.class);
        }
    }

    @EventHandler
    public void onRendererUnregistered(ServiceUnregisterEvent event) {
        if (event.getProvider().getService() == RelationChatRenderer.class) {
            renderer = Bukkit.getServicesManager().load(RelationChatRenderer.class);
        }
    }

    // this is for handling slashless command usage and faction/alliance chat, set at lowest priority so Factions gets to them first
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerEarlyChat(AsyncPlayerChatEvent event) {
        Player talkingPlayer = event.getPlayer();
        String msg = event.getMessage();
        MemoryFPlayer me = (MemoryFPlayer) FPlayers.getInstance().getByPlayer(talkingPlayer);
        MemoryFPlayer.WarpPrompt prompt = me.getWarpPrompt();
        if (prompt != null) {
            event.setCancelled(true);
            if (!prompt.claim()) return;
            String name = prompt.getName();
            Faction faction = me.getFaction();
            FactionWarp warp = faction.getWarp(name);
            // A travel perk can eliminate the entire delay. Even that path must run on the player's thread.
            FactionsPlugin.getInstance().getTaskScheduler().runForEntity("faction-warp-password", talkingPlayer, () -> {
                if (!me.finishWarpPrompt(prompt)) return;
                if (!talkingPlayer.isOnline() || me.getPlayer() != talkingPlayer || me.getFaction() != faction) return;
                TL.message(me, ChatColor.DARK_GRAY + msg.replaceAll("(?s).", "*"));
                if (!prompt.matches(warp) || faction.getWarp(name) != warp) {
                    TL.COMMAND_FWARP_INVALID_WARP.send(me, new Refactor("<name>", name));
                } else if (msg.isEmpty() || !msg.equals(warp.getPassword())) {
                    TL.COMMAND_FWARP_INVALID_PASSWORD.send(me);
                } else {
                    WarmUpUtil.warp(me, faction, name, warp, AtlasConfig.getInstance().getFaction().getFactionWarpWarmup());
                }
            });
            return;
        }

        FactionChatMode chat = me.getChatMode();
        //Is it a MOD chat
        if (chat == FactionChatMode.MOD) {
            Faction myFaction = me.getFaction();

            String message = String.format(Conf.modChatFormat, ChatColor.stripColor(me.getNameAndTag()), msg);

            //Send to all mods
            if (me.getRole().isAtLeast(Role.MODERATOR)) {
                // Iterates only through the factions' members so we enhance performance.
                for (FPlayer fplayer : myFaction.getFPlayers()) {
                    if (fplayer.getRole().isAtLeast(Role.MODERATOR)) {
                        TL.message(fplayer, message);
                    } else if (fplayer.isSpyingChat() && me != fplayer) {
                        TL.message(fplayer, "[MCspy]: " + message);
                    }
                }
            } else {
                // Just in case player gets demoted while in faction chat.
                TL.COMMAND_CHAT_MOD_ONLY.send(me);
                event.setCancelled(true);
                me.setChatMode(FactionChatMode.FACTION);
                return;
            }


            Bukkit.getLogger().log(Level.INFO, ChatColor.stripColor("Mod Chat: " + message));

            event.setCancelled(true);
        } else if (chat == FactionChatMode.FACTION) {
            Faction myFaction = me.getFaction();

            sendFactionChat(me, msg, false);
            if (AtlasConfig.getInstance().getPlugin().isGatewayWebChat()) {
                FactionsPlugin plugin = FactionsPlugin.getInstance();
                plugin.getTaskScheduler().runGlobal("gateway-faction-chat",
                        () -> plugin.getGateway().factionChat(me, myFaction, msg));
            }

            event.setCancelled(true);
        } else if (chat == FactionChatMode.ALLIANCE) {
            Faction myFaction = me.getFaction();

            String message = String.format(Conf.allianceChatFormat, ChatColor.stripColor(me.getNameAndTag()), msg);

            //Send message to our own faction
            TL.message(myFaction, message);

            //Send to all our allies
            for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
                if (myFaction.getRelationTo(fplayer) == Relation.ALLY && !fplayer.isIgnoreAllianceChat()) {
                    TL.message(fplayer, message);
                } else if (fplayer.isSpyingChat() && me != fplayer) {
                    TL.message(fplayer, "[ACspy]: " + message);
                }
            }

            //Bukkit.getLogger().log(Level.INFO, ChatColor.stripColor("AllianceChat: " + message));

            event.setCancelled(true);
        } else if (chat == FactionChatMode.TRUCE) {
            Faction myFaction = me.getFaction();

            String message = String.format(Conf.truceChatFormat, ChatColor.stripColor(me.getNameAndTag()), msg);

            //Send message to our own faction
            TL.message(myFaction, message);

            //Send to all our truces
            for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
                if (myFaction.getRelationTo(fplayer) == Relation.TRUCE) {
                    TL.message(fplayer, message);
                } else if (fplayer.isSpyingChat() && fplayer != me) {
                    TL.message(fplayer, "[TCspy]: " + message);
                }
            }

            //Bukkit.getLogger().log(Level.INFO, ChatColor.stripColor("TruceChat: " + message));
            event.setCancelled(true);
        } else if (chat == FactionChatMode.PUBLIC && AtlasConfig.getInstance().getPlugin().isGatewayServerChat()) {
            publicChats.put(event, Collections.emptySet());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPublicChat(AsyncPlayerChatEvent event) {
        Set<Player> delivered = publicChats.remove(event);
        if (delivered == null || event.isCancelled()) return;
        if (!delivered.isEmpty() && !event.getRecipients().isEmpty()) return;
        Set<Player> audience = delivered.isEmpty() ? new HashSet<>(event.getRecipients()) : delivered;
        if (audience.isEmpty()) return;
        Player sender = event.getPlayer();
        String text = event.getMessage();
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        plugin.getTaskScheduler().runGlobal("gateway-server-chat", () -> {
            if (!sender.isOnline() || !audience.equals(new HashSet<>(Bukkit.getOnlinePlayers()))) return;
            plugin.getGateway().serverChat(FPlayers.getInstance().getByPlayer(sender), text);
        });
    }

    // this is for handling insertion of the player's faction tag, set at highest priority to give other plugins a chance to modify chat first
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        // Are we to insert the Faction tag into the format?
        // If we are not to insert it - we are done.
        if (!Conf.chatTagEnabled || Conf.chatTagHandledByAnotherPlugin) {
            return;
        }

        Player talkingPlayer = event.getPlayer();
        String msg = event.getMessage();
        String eventFormat = event.getFormat();
        FPlayer me = FPlayers.getInstance().getByPlayer(talkingPlayer);
        int InsertIndex;

        if (!Conf.chatTagReplaceString.isEmpty() && eventFormat.contains(Conf.chatTagReplaceString)) {
            // we're using the "replace" method of inserting the faction tags
            if (eventFormat.contains(Conf.chatTagReplaceTitleString)) {
                eventFormat = eventFormat.replace(Conf.chatTagReplaceTitleString, me.getTitle());
            }

            InsertIndex = eventFormat.indexOf(Conf.chatTagReplaceString);
            eventFormat = eventFormat.replace(Conf.chatTagReplaceString, TL.NOFACTION_PREFIX.toString());
            Conf.chatTagPadAfter = false;
            Conf.chatTagPadBefore = false;
        } else if (!Conf.chatTagInsertAfterString.isEmpty() && eventFormat.contains(Conf.chatTagInsertAfterString)) {
            // we're using the "insert after string" method
            InsertIndex = eventFormat.indexOf(Conf.chatTagInsertAfterString) + Conf.chatTagInsertAfterString.length();
        } else if (!Conf.chatTagInsertBeforeString.isEmpty() && eventFormat.contains(Conf.chatTagInsertBeforeString)) {
            // we're using the "insert before string" method
            InsertIndex = eventFormat.indexOf(Conf.chatTagInsertBeforeString);
        } else {
            // we'll fall back to using the index place method
            InsertIndex = Conf.chatTagInsertIndex;
            if (InsertIndex > eventFormat.length()) {
                return;
            }
        }

        String formatStart = eventFormat.substring(0, InsertIndex) + ((Conf.chatTagPadBefore && !me.getChatTag().isEmpty() && !me.getFaction().isWilderness()) ? " " : "");
        String formatEnd = ((Conf.chatTagPadAfter && !me.getChatTag().isEmpty() && !me.getFaction().isWilderness()) ? " " : "") + eventFormat.substring(InsertIndex);

        String nonColoredMsgFormat = formatStart + me.getChatTag().trim() + formatEnd;

        // Relation Colored?
        if (Conf.chatTagRelationColored) {
            RelationChatRenderer current = renderer;
            if (current != null) {
                boolean deferred = false;
                try {
                    deferred = current.defer(event, viewer -> formatStart
                            + me.getChatTag(FPlayers.getInstance().getByPlayer(viewer)).trim() + formatEnd);
                } catch (RuntimeException failure) {
                    LOGGER.log(Level.WARNING, "Chat renderer failed. Falling back to Atlas delivery.", failure);
                }
                if (event.isCancelled()) return;
                if (deferred) {
                    publicChats.remove(event);
                    event.setFormat(nonColoredMsgFormat);
                    return;
                }
            }

            for (Player listeningPlayer : event.getRecipients()) {
                FPlayer you = FPlayers.getInstance().getByPlayer(listeningPlayer);
                String yourFormat = formatStart + me.getChatTag(you).trim() + formatEnd;
                try {
                    listeningPlayer.sendMessage(String.format(yourFormat, talkingPlayer.getDisplayName(), msg));
                } catch (UnknownFormatConversionException ex) {
                    Conf.chatTagInsertIndex = 0;
                    TL.print(Level.SEVERE, "Critical error in chat message formatting!");
                    TL.print(Level.SEVERE, "NOTE: This has been automatically fixed right now by setting chatTagInsertIndex to 0.");
                    TL.print(Level.SEVERE, "For a more proper fix, please read this regarding chat configuration: http://massivecraft.com/plugins/factions/config#Chat_configuration");
                    return;
                }
            }

            // Messages are sent to players individually
            // This still leaves a chance for other plugins to pick it up
            if (publicChats.containsKey(event)) publicChats.put(event, new HashSet<>(event.getRecipients()));
            event.getRecipients().clear();
        }
        // Message with no relation color.
        event.setFormat(nonColoredMsgFormat);
    }
}
