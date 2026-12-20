package com.massivecraft.factions.gateway;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.listeners.FactionsChatListener;
import com.massivecraft.factions.menu.menus.PermissionMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionPermissionAction;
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
import java.util.logging.Level;

// Owned by GatewayBridge on the game thread. Nothing survives a disconnect or restart.
final class GatewayPortal {

    private final Map<String, Approval> approvals = new HashMap<>();

    private static final class Approval {
        String session = UUID.randomUUID().toString();
        boolean publicProfile;
        boolean publicFaction;
        boolean control;
        boolean chat;
        long lastAction;
        final Deque<Map<String, Object>> messages = new ArrayDeque<>();
        Map<String, Object> receipt;
    }

    void clear() {
        approvals.clear();
    }

    void retire(String ref) {
        if (GatewayAuth.playerReference(ref)) {
            approvals.remove(ref);
        } else {
            int separator = ref.lastIndexOf(':') + 1;
            Approval approval = approvals.get(ref.substring(0, separator) + "player-" + ref.substring(separator));
            if (approval != null) {
                approval.control = false;
                approval.publicFaction = false;
                approval.session = UUID.randomUUID().toString();
            }
        }
    }

    void retain(Set<String> linked, Set<String> active) {
        approvals.keySet().removeIf(ref -> !linked.contains(ref) || !active.contains(ref.substring(ref.length() - 36)));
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
                .allows("f", "chat faction")));
    }

    Boolean toggle(String ref, FPlayer player, String option) {
        Approval approval = approvals.computeIfAbsent(ref, ignored -> new Approval());
        approval.session = UUID.randomUUID().toString();
        switch (option) {
            case "profile":
                return approval.publicProfile = !approval.publicProfile;
            case "faction":
                if (!leader(player)) return null;
                return approval.publicFaction = !approval.publicFaction;
            case "control":
                if (!leader(player) || !Permission.API.has(player.getPlayer())) return null;
                return approval.control = !approval.control;
            case "chat":
                if (!approval.chat && (!player.isOnline() || !mayChat(player))) return null;
                approval.messages.clear();
                return approval.chat = !approval.chat;
            default:
                return null;
        }
    }

    Map<String, Object> view(String ref, FPlayer player) {
        Faction faction = player.getFaction();
        Approval approval = approvals.computeIfAbsent(ref, ignored -> new Approval());
        if (!leader(player)) {
            approval.publicFaction = false;
            approval.control = false;
        }
        if (approval.chat && !mayChat(player)) {
            approval.chat = false;
            approval.messages.clear();
        }
        Map<String, Object> result = new HashMap<>();
        result.put("session", approval.session);
        result.put("role", player.getRole().name());
        result.put("description", faction.getDescription());
        result.put("open", faction.getOpen());
        result.put("publicProfile", approval.publicProfile);
        result.put("publicFaction", approval.publicFaction);
        result.put("control", approval.control);
        result.put("chatAvailable", chatAvailable());
        result.put("chat", approval.chat);
        if (approval.receipt != null) result.put("receipt", approval.receipt);
        if (approval.chat) {
            trim(approval, System.currentTimeMillis());
            result.put("messages", new ArrayList<>(approval.messages));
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
            if (!approval.control || (Conf.useLockedPermissions && Conf.lockedPermissions.contains(action))) continue;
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

    private void trim(Approval approval, long now) {
        while (!approval.messages.isEmpty() && (approval.messages.size() > 20
                || (Long) approval.messages.getFirst().get("time") <= now - 300000)) {
            approval.messages.removeFirst();
        }
    }

    void record(FPlayer sender, String text, boolean web) {
        if (!chatAvailable() || !PortalAction.valid("chat", text, "", "")) return;
        long now = System.currentTimeMillis();
        Map<String, Object> line = new HashMap<>();
        line.put("name", sender.getName());
        line.put("text", text);
        line.put("web", web);
        line.put("time", now);
        for (FPlayer member : sender.getFaction().getFPlayers()) {
            Approval approval = approvals.get(GatewaySnapshot.playerReference(sender.getFaction(), member.getId()));
            if (approval == null || !approval.chat || member.isIgnored(sender.getId())) continue;
            approval.messages.addLast(line);
            trim(approval, now);
        }
    }

    void apply(FactionsPlugin plugin, Map<String, String> command, long now) {
        String ref = command.get("ref");
        Approval approval = approvals.get(ref);
        if (approval == null || !approval.session.equals(command.get("session"))) return;
        FPlayer actor = GatewaySnapshot.member(ref);
        String type = command.get("type");
        String value = command.get("value");
        String role = command.get("role");
        String permission = command.get("permission");
        String id = command.get("id");
        String expires = command.get("expires");
        if (actor == null || !PortalAction.valid(type, value, role, permission)
                || id == null || !id.matches("[a-f0-9-]{36}") || expires == null || !expires.matches("[0-9]{13}")
                || (approval.receipt != null && id.equals(approval.receipt.get("id")))) return;
        boolean success = false;
        boolean chat = "chat".equals(type);
        try {
            long deadline = Long.parseLong(expires);
            if (deadline > now && deadline <= now + 15000 && !plugin.isLocked() && approval.lastAction <= now - 2000) {
                approval.lastAction = now;
                if (chat && approval.chat && mayChat(actor)) {
                    FactionsChatListener.sendFactionChat(actor, value, true);
                    record(actor, value, true);
                    success = true;
                } else if (!chat && approval.control && leader(actor) && actor.isOnline()
                        && Permission.API.has(actor.getPlayer()) && Permission.LINK.has(actor.getPlayer())) {
                    success = edit(actor, type, value, role, permission);
                }
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Could not apply AtlasWeb action " + type, failure);
        }
        if (!chat) {
            String change = "description".equals(type) ? type : type + " " + role + " " + permission + " " + value;
            plugin.getLogger().info("AtlasWeb " + (success ? "applied" : "denied") + " " + change
                    + " faction=" + actor.getFactionId() + " player=" + actor.getId());
        }
        Map<String, Object> receipt = new HashMap<>();
        receipt.put("id", id);
        receipt.put("ok", success);
        approval.receipt = receipt;
    }

    private boolean edit(FPlayer actor, String type, String value, String roleName, String permission) {
        Faction faction = actor.getFaction();
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(actor.getPlayer(), actor);
        if ("description".equals(type)) {
            if (!Permission.DESCRIPTION.has(actor.getPlayer()) || !restrictions.allows("f", "desc " + value)
                    || faction.getAccess(actor, PermissableAction.DESCRIPTION) != Access.ALLOW) return false;
            faction.setDescription(value);
            return true;
        }
        if ("open".equals(type)) {
            if (!Permission.OPEN.has(actor.getPlayer()) || !restrictions.allows("f", "open " + value)
                    || faction.getAccess(actor, PermissableAction.OPEN) != Access.ALLOW) return false;
            faction.setOpen("yes".equals(value));
            return true;
        }
        if (!Permission.PERMISSIONS.has(actor.getPlayer()) || !restrictions.allows("f", "perm")
                || faction.getAccess(actor, PermissableAction.PERMISSION) != Access.ALLOW) return false;
        for (PermissableAction action : AtlasConfig.getInstance().getMenu().getPermissionSlots().keySet()) {
            if (action == PermissableAction.DISGUISE || !action.name().equals(permission)) continue;
            Role role = Role.valueOf(roleName);
            Access access = Access.valueOf(value);
            if (!faction.setPermission(role, action, access)) return false;
            Records.getInstance().addRecord(faction, FactionAction.PERMISSION,
                    new FactionPermissionAction(actor.getPlayer(), PermissionMenu.SpecialType.getByPermissable(role), action, access));
            return true;
        }
        return false;
    }
}
