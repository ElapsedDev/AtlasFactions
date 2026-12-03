package com.massivecraft.factions.spi;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public final class DomainSettings {

    private static final Provider DEFAULT_PROVIDER = new DefaultProvider();
    private static Provider provider = DEFAULT_PROVIDER;

    private DomainSettings() {}

    public static void install(Provider provider) {
        DomainSettings.provider = Objects.requireNonNull(provider, "provider");
    }

    public static void reset() {
        provider = DEFAULT_PROVIDER;
    }

    public static String rolePrefix(Role role) {
        return provider.rolePrefix(role);
    }

    public static Map<PermissableAction, Access> defaultActions(Permissable permissable) {
        Map<PermissableAction, Access> configured = provider.defaultActions(permissable);
        EnumMap<PermissableAction, Access> snapshot = new EnumMap<>(PermissableAction.class);

        if (configured != null) snapshot.putAll(configured);

        return Collections.unmodifiableMap(snapshot);
    }

    public static ChatColor relationColor(Relation relation) {
        return provider.relationColor(relation);
    }

    public static boolean denyBuild(Relation relation, boolean online) {
        return provider.denyBuild(relation, online);
    }

    public static boolean painBuild(Relation relation, boolean online) {
        return provider.painBuild(relation, online);
    }

    public static boolean denyUsage(Relation relation) {
        return provider.denyUsage(relation);
    }

    public static String relationContext(String value, FPlayer fPlayer) {
        return provider.relationContext(value, fPlayer);
    }

    public interface Provider {

        String rolePrefix(Role role);

        Map<PermissableAction, Access> defaultActions(Permissable permissable);

        ChatColor relationColor(Relation relation);

        boolean denyBuild(Relation relation, boolean online);

        boolean painBuild(Relation relation, boolean online);

        boolean denyUsage(Relation relation);

        String relationContext(String value, FPlayer fPlayer);
    }

    private static final class DefaultProvider implements Provider {

        @Override
        public String rolePrefix(Role role) {
            switch (role) {
                case LEADER:
                    return "***";
                case COLEADER:
                    return "**";
                case MODERATOR:
                    return "*";
                case NORMAL:
                    return "+";
                case RECRUIT:
                    return "-";
                default:
                    return "";
            }
        }

        @Override
        public Map<PermissableAction, Access> defaultActions(Permissable permissable) {
            EnumMap<PermissableAction, Access> defaults = new EnumMap<>(PermissableAction.class);
            Access access = permissable == Role.LEADER
                    || permissable == Role.COLEADER
                    || permissable == Role.MODERATOR
                    ? Access.ALLOW
                    : Access.DENY;

            for (PermissableAction action : PermissableAction.values()) {
                defaults.put(action, access);
            }

            return defaults;
        }

        @Override
        public ChatColor relationColor(Relation relation) {
            switch (relation) {
                case MEMBER:
                    return ChatColor.GREEN;
                case ALLY:
                    return ChatColor.LIGHT_PURPLE;
                case TRUCE:
                    return ChatColor.AQUA;
                case NEUTRAL:
                    return ChatColor.WHITE;
                case ENEMY:
                default:
                    return ChatColor.RED;
            }
        }

        @Override
        public boolean denyBuild(Relation relation, boolean online) {
            return relation != Relation.MEMBER;
        }

        @Override
        public boolean painBuild(Relation relation, boolean online) {
            return false;
        }

        @Override
        public boolean denyUsage(Relation relation) {
            return relation != Relation.MEMBER;
        }

        @Override
        public String relationContext(String value, FPlayer fPlayer) {
            return value;
        }
    }
}
