package com.massivecraft.factions.gateway;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;
import com.massivecraft.factions.listeners.FactionsChatListener;
import com.massivecraft.factions.menu.menus.PermissionMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionPermissionAction;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;

// Game-thread state belongs to the current web link and survives a Minecraft logout.
final class GatewayPortal {

    private final Map<String, Session> sessions = new HashMap<>();

    private static final class Session {
        final String binding;
        String id = UUID.randomUUID().toString();
        long lastAction;
        final Deque<Map<String, Object>> messages = new ArrayDeque<>();
        final ServerChatAccess serverAccess = new ServerChatAccess();
        final Deque<Map<String, Object>> serverMessages = new ArrayDeque<>();
        Map<String, Object> receipt;
        Map<String, String> pending;
        CompletableFuture<Boolean> check;
        PermissionIntegration provider;

        Session(String binding) {
            this.binding = binding;
        }

        void invalidate() {
            id = UUID.randomUUID().toString();
            receipt = null;
            serverAccess.reset();
            if (check != null) check.cancel(false);
            pending = null;
            check = null;
            provider = null;
        }
    }

    void clear() {
        for (Session session : sessions.values()) session.invalidate();
        sessions.clear();
    }

    String binding(String ref) {
        Session session = sessions.get(ref);
        return session == null ? null : session.binding;
    }

    void retire(String ref) {
        if (GatewayAuth.playerReference(ref)) {
            Session previous = sessions.remove(ref);
            if (previous != null) previous.invalidate();
            FPlayer member = GatewaySnapshot.member(ref);
            if (member instanceof MemoryFPlayer) ((MemoryFPlayer) member).setPortalApproval(null);
        } else {
            int separator = ref.lastIndexOf(':') + 1;
            Session session = sessions.get(ref.substring(0, separator) + "player-" + ref.substring(separator));
            if (session != null) session.invalidate();
        }
    }

    void retain(Set<String> linked, Set<String> active, Map<String, String> bindings) {
        sessions.entrySet().removeIf(entry -> {
            if (entry.getValue().binding.equals(bindings.get(entry.getKey())) && linked.contains(entry.getKey())
                    && active.contains(entry.getKey().substring(entry.getKey().length() - 36))) return false;
            entry.getValue().invalidate();
            FPlayer member = GatewaySnapshot.member(entry.getKey());
            if (member instanceof MemoryFPlayer) ((MemoryFPlayer) member).setPortalApproval(null);
            return true;
        });
        bindings.forEach((ref, binding) -> {
            if (ref.length() >= 36 && linked.contains(ref) && GatewayAuth.playerReference(ref)
                    && active.contains(ref.substring(ref.length() - 36))) {
                sessions.computeIfAbsent(ref, ignored -> new Session(binding));
            }
        });
    }

    private PortalApproval current(Session session, MemoryFPlayer member) {
        PortalApproval approval = member.getPortalApproval();
        if (approval == null) return PortalApproval.empty(session.binding);
        if (!session.binding.equals(approval.getBinding())) {
            member.setPortalApproval(null);
            return PortalApproval.empty(session.binding);
        }
        if (!leader(member) && (approval.hasControl() || approval.isPublicFaction())) {
            approval = approval.withoutLeadership();
            member.setPortalApproval(approval);
        }
        return approval;
    }

    private boolean leader(FPlayer player) {
        return player.getRole() == Role.LEADER && player.getFaction().getFPlayerLeader() == player;
    }

    private boolean chatAvailable() {
        return Conf.factionOnlyChat && AtlasConfig.getInstance().getPlugin().isGatewayWebChat();
    }

    private boolean mayChat(FPlayer player) {
        return chatAvailable() && (!player.isOnline() || (Permission.CHAT.has(player.getPlayer())
                && Permission.LINK.has(player.getPlayer()) && CommandRestrictions.forPlayer(player.getPlayer(), player)
                .allows("f", "chat f")));
    }

    Boolean toggle(String ref, FPlayer player, String option) {
        Session session = sessions.get(ref);
        if (session == null || !(player instanceof MemoryFPlayer) || !player.isOnline()
                || player.isAlt() || !Permission.LINK.has(player.getPlayer())) return null;
        MemoryFPlayer member = (MemoryFPlayer) player;
        PortalApproval approval = current(session, member);
        boolean enabled;
        switch (option) {
            case "profile":
                enabled = !approval.isPublicProfile();
                approval = approval.withPublicProfile(enabled);
                break;
            case "faction":
                if (!leader(player)) return null;
                enabled = !approval.isPublicFaction();
                approval = approval.withPublicFaction(enabled);
                break;
            case "control":
                if (!leader(player)) return null;
                enabled = !approval.hasControl();
                if (enabled) {
                    approval = allowedInTerritory(player, allowedControls(player, approval.withControls(true, true, true)));
                    if (!approval.hasControl()) return null;
                } else {
                    approval = approval.withControls(false, false, false);
                }
                break;
            case "serverchat":
                enabled = !approval.isServerChat();
                if (enabled && !ServerChatAccess.allowedInGame(player)) return null;
                session.serverMessages.clear();
                approval = approval.withServerChat(enabled);
                break;
            case "chat":
                enabled = !approval.isChat();
                if (enabled && !mayChat(player)) return null;
                session.messages.clear();
                approval = approval.withChat(enabled);
                break;
            default:
                return null;
        }
        member.setPortalApproval(approval);
        session.invalidate();
        return enabled;
    }

    private static PortalApproval allowedControls(FPlayer player, PortalApproval approval) {
        if (!Permission.LINK.has(player.getPlayer()) || !Permission.API.has(player.getPlayer())) {
            return approval.withControls(false, false, false);
        }
        return approval.withControls(
                approval.isDescription() && Permission.DESCRIPTION.has(player.getPlayer()),
                approval.isOpen() && Permission.OPEN.has(player.getPlayer()),
                approval.isPermissions() && Permission.PERMISSIONS.has(player.getPlayer()));
    }

    private static PortalApproval allowedInTerritory(FPlayer player, PortalApproval approval) {
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(player.getPlayer(), player);
        return approval.withControls(
                approval.isDescription() && restrictions.allows("f", "desc"),
                approval.isOpen() && restrictions.allows("f", "open"),
                approval.isPermissions() && restrictions.allows("f", "perm"));
    }

    // An online check can narrow an existing grant. Expanding it always requires another /f link control.
    static void recheckOnline(FPlayer player, boolean quitting) {
        if (!(player instanceof MemoryFPlayer) || !player.isOnline()) return;
        MemoryFPlayer member = (MemoryFPlayer) player;
        PortalApproval approval = member.getPortalApproval();
        if (approval == null || !approval.hasControl()) return;
        // Permission attachments may already be cleared when Bukkit publishes PlayerQuitEvent.
        member.setPortalApproval(quitting ? allowedInTerritory(member, approval) : allowedControls(member, approval));
    }

    Map<String, Object> view(String ref, FPlayer player) {
        Faction faction = player.getFaction();
        Session session = sessions.get(ref);
        if (session == null || !(player instanceof MemoryFPlayer)) return null;
        MemoryFPlayer owner = (MemoryFPlayer) player;
        PortalApproval approval = current(session, owner);
        if (approval.isChat() && !mayChat(player)) {
            approval = approval.withChat(false);
            owner.setPortalApproval(approval);
            session.messages.clear();
        }
        PortalApproval available = approval;
        if (approval.hasControl() && player.isOnline()) {
            PortalApproval permitted = allowedControls(player, approval);
            if (permitted != approval) owner.setPortalApproval(permitted);
            approval = permitted;
            available = allowedInTerritory(player, approval);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("session", session.id);
        result.put("role", player.getRole().name());
        result.put("description", faction.getDescription());
        result.put("open", faction.getOpen());
        result.put("publicProfile", approval.isPublicProfile());
        result.put("publicFaction", approval.isPublicFaction());
        result.put("control", approval.hasControl());
        if (leader(player)) {
            result.put("online", player.isOnline());
            Map<String, Boolean> controls = new HashMap<>();
            controls.put("description", available.isDescription());
            controls.put("open", available.isOpen());
            controls.put("permissions", available.isPermissions());
            result.put("controls", controls);
        }
        result.put("chatAvailable", chatAvailable());
        result.put("chat", approval.isChat());
        long now = System.currentTimeMillis();
        boolean serverChatAllowed = approval.isServerChat() && session.serverAccess.canRead(player, now);
        result.put("serverChatAvailable", ServerChatAccess.enabled());
        result.put("serverChat", approval.isServerChat());
        result.put("serverChatAllowed", serverChatAllowed);
        if (serverChatAllowed) {
            trim(session.serverMessages, now);
            result.put("serverMessages", new ArrayList<>(session.serverMessages));
        } else {
            session.serverMessages.clear();
        }
        if (session.receipt != null) result.put("receipt", session.receipt);
        if (approval.isChat()) {
            trim(session.messages, now);
            result.put("messages", new ArrayList<>(session.messages));
        }
        List<Map<String, String>> roster = new ArrayList<>();
        for (FPlayer member : faction.getFPlayers()) {
            if (member.isAlt() || member.getName() == null) continue;
            Map<String, String> row = new HashMap<>();
            row.put("name", member.getName());
            row.put("role", member.getRole().name());
            roster.add(row);
            if (roster.size() == 128) break;
        }
        result.put("roster", roster);
        Map<String, Boolean> permissions = new HashMap<>();
        Map<String, Map<String, Boolean>> roles = new HashMap<>();
        for (PermissableAction action : AtlasConfig.getInstance().getMenu().getPermissionSlots().keySet()) {
            if (action == PermissableAction.DISGUISE) continue;
            permissions.put(action.name(), faction.getAccess(player, action) == Access.ALLOW);
            if (!available.isPermissions() || (Conf.useLockedPermissions && Conf.lockedPermissions.contains(action))) continue;
            for (Role role : Role.values()) {
                if (role == Role.LEADER) continue;
                roles.computeIfAbsent(role.name(), ignored -> new HashMap<>())
                        .put(action.name(), faction.getAccess(role, action) == Access.ALLOW);
            }
        }
        result.put("permissions", permissions);
        result.put("roles", roles);
        return result;
    }

    private void trim(Deque<Map<String, Object>> messages, long now) {
        while (!messages.isEmpty() && (messages.size() > 20 || (Long) messages.getFirst().get("time") <= now - 300000)) {
            messages.removeFirst();
        }
    }

    private Map<String, Object> message(FPlayer sender, String text, boolean web, long now) {
        Map<String, Object> line = new HashMap<>();
        line.put("name", sender.getName());
        line.put("text", text);
        line.put("web", web);
        line.put("time", now);
        return line;
    }

    void recordServer(FPlayer sender, String text, boolean web) {
        if (!ServerChatAccess.enabled() || !PortalAction.valid("serverchat", text, "", "")) return;
        long now = System.currentTimeMillis();
        Map<String, Object> line = message(sender, text, web, now);
        for (Map.Entry<String, Session> entry : sessions.entrySet()) {
            Session session = entry.getValue();
            FPlayer viewer = GatewaySnapshot.member(entry.getKey());
            if (!(viewer instanceof MemoryFPlayer) || viewer.isIgnored(sender.getId())
                    || !current(session, (MemoryFPlayer) viewer).isServerChat()
                    || !session.serverAccess.canRead(viewer, now)) continue;
            session.serverMessages.addLast(line);
            trim(session.serverMessages, now);
        }
    }

    void record(FPlayer sender, String text, boolean web) {
        if (!chatAvailable() || !PortalAction.valid("chat", text, "", "")) return;
        long now = System.currentTimeMillis();
        Map<String, Object> line = message(sender, text, web, now);
        for (FPlayer member : sender.getFaction().getFPlayers()) {
            Session session = sessions.get(GatewaySnapshot.playerReference(sender.getFaction(), member.getId()));
            if (session == null || !(member instanceof MemoryFPlayer) || member.isIgnored(sender.getId())) continue;
            if (!current(session, (MemoryFPlayer) member).isChat()) continue;
            session.messages.addLast(line);
            trim(session.messages, now);
        }
    }

    void apply(FactionsPlugin plugin, Map<String, String> command, long now) {
        String ref = command.get("ref");
        Session session = sessions.get(ref);
        if (session == null || !session.id.equals(command.get("session")) || session.pending != null) return;
        FPlayer actor = GatewaySnapshot.member(ref);
        String type = command.get("type");
        String id = command.get("id");
        String expires = command.get("expires");
        if (!(actor instanceof MemoryFPlayer) || !PortalAction.valid(type, command.get("value"), command.get("role"),
                command.get("permission")) || id == null || !id.matches("[a-f0-9-]{36}")
                || expires == null || !expires.matches("[0-9]{13}")
                || (session.receipt != null && id.equals(session.receipt.get("id")))) return;
        long deadline = Long.parseLong(expires);
        boolean accepted = deadline > now && deadline <= now + 15000
                && !plugin.isLocked() && session.lastAction <= now - 2000;
        if (accepted) session.lastAction = now;
        if (accepted && !"chat".equals(type) && !actor.isOnline()) {
            PortalApproval approval = current(session, (MemoryFPlayer) actor);
            boolean serverChat = "serverchat".equals(type);
            boolean approved = serverChat ? approval.isServerChat() && ServerChatAccess.allowedInGame(actor)
                    : leader(actor) && approval.permits(type);
            if (!approved) {
                complete(plugin, session, command, actor, false);
                return;
            }
            try {
                session.provider = PermissionHook.getInstance();
                session.check = serverChat ? ServerChatAccess.checkOffline(session.provider, actor)
                        : PermissionHook.checkOfflineEdit(UUID.fromString(actor.getId()),
                                Permission.LINK.node, Permission.API.node, permission(type).node);
                session.pending = command;
                return;
            } catch (RuntimeException | LinkageError failure) {
                plugin.getLogger().log(Level.WARNING, "Could not start offline permission check", failure);
            }
        }
        complete(plugin, session, command, actor, accepted && ("chat".equals(type) || actor.isOnline()));
    }

    // Only the game thread consumes a completed lookup, after a new signed sync confirms the link.
    void finishChecks(FactionsPlugin plugin, long now) {
        for (Session session : sessions.values()) {
            Map<String, String> command = session.pending;
            if (command == null) continue;
            boolean timely = Long.parseLong(command.get("expires")) > now;
            if (timely && !session.check.isDone()) continue;
            boolean granted = false;
            try {
                granted = timely && session.provider == PermissionHook.getInstance()
                        && Boolean.TRUE.equals(session.check.getNow(false));
                if (!timely) session.check.cancel(false);
            } catch (CompletionException | CancellationException failure) {
                plugin.getLogger().log(Level.WARNING, "Could not verify offline permissions", failure);
            }
            session.pending = null;
            session.check = null;
            session.provider = null;
            FPlayer actor = GatewaySnapshot.member(command.get("ref"));
            if (actor instanceof MemoryFPlayer && session.id.equals(command.get("session"))) {
                complete(plugin, session, command, actor, granted);
            }
        }
    }

    private void complete(FactionsPlugin plugin, Session session, Map<String, String> command,
                          FPlayer actor, boolean accepted) {
        String type = command.get("type");
        String value = command.get("value");
        String role = command.get("role");
        String permission = command.get("permission");
        boolean success = false;
        boolean chat = PortalAction.isChat(type);
        try {
            PortalApproval approval = current(session, (MemoryFPlayer) actor);
            if (accepted && !plugin.isLocked()) {
                if ("serverchat".equals(type) && approval.isServerChat() && ServerChatAccess.allowedInGame(actor)) {
                    FactionsChatListener.sendServerChat(actor, value);
                    recordServer(actor, value, true);
                    success = true;
                } else if ("chat".equals(type) && approval.isChat() && mayChat(actor)) {
                    FactionsChatListener.sendFactionChat(actor, value, true);
                    record(actor, value, true);
                    success = true;
                } else if (!chat && approval.permits(type) && leader(actor)) {
                    success = edit(actor, type, value, role, permission);
                }
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Could not apply AtlasWeb action " + type, failure);
        }
        if (!chat) {
            String change = "description".equals(type) ? type : type + " " + role + " " + permission + " " + value;
            plugin.getLogger().info("AtlasWeb " + (success ? "applied" : "denied") + " " + change
                    + " faction=" + actor.getFactionId() + " player=" + actor.getId() + " online=" + actor.isOnline());
        }
        Map<String, Object> receipt = new HashMap<>();
        receipt.put("id", command.get("id"));
        receipt.put("ok", success);
        session.receipt = receipt;
    }

    private static Permission permission(String type) {
        if ("description".equals(type)) return Permission.DESCRIPTION;
        if ("open".equals(type)) return Permission.OPEN;
        return Permission.PERMISSIONS;
    }

    private boolean edit(FPlayer actor, String type, String value, String roleName, String permission) {
        Faction faction = actor.getFaction();
        boolean online = actor.isOnline();
        if (online && (!Permission.API.has(actor.getPlayer()) || !Permission.LINK.has(actor.getPlayer())
                || !permission(type).has(actor.getPlayer()))) return false;
        CommandRestrictions restrictions = online ? CommandRestrictions.forPlayer(actor.getPlayer(), actor)
                : CommandRestrictions.forOfflineMember(actor);
        if ("description".equals(type)) {
            if (!restrictions.allows("f", "desc " + value)
                    || faction.getAccess(actor, PermissableAction.DESCRIPTION) != Access.ALLOW) return false;
            faction.setDescription(value);
            return true;
        }
        if ("open".equals(type)) {
            if (!restrictions.allows("f", "open " + value)
                    || faction.getAccess(actor, PermissableAction.OPEN) != Access.ALLOW) return false;
            faction.setOpen("yes".equals(value));
            return true;
        }
        if (!restrictions.allows("f", "perm")
                || faction.getAccess(actor, PermissableAction.PERMISSION) != Access.ALLOW) return false;
        for (PermissableAction action : AtlasConfig.getInstance().getMenu().getPermissionSlots().keySet()) {
            if (action == PermissableAction.DISGUISE || !action.name().equals(permission)) continue;
            Role role = Role.valueOf(roleName);
            Access access = Access.valueOf(value);
            if (!faction.setPermission(role, action, access)) return false;
            Records.getInstance().addRecord(faction, FactionAction.PERMISSION,
                    new FactionPermissionAction(UUID.fromString(actor.getId()),
                            PermissionMenu.SpecialType.getByPermissable(role), action, access));
            return true;
        }
        return false;
    }
}
