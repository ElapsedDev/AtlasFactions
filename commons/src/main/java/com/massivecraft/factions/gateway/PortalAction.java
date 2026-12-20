package com.massivecraft.factions.gateway;

import java.util.Arrays;
import java.util.List;

public final class PortalAction {

    private static final List<String> ROLES = Arrays.asList("COLEADER", "MODERATOR", "NORMAL", "RECRUIT");

    private PortalAction() {
    }

    public static boolean valid(String type, String value, String role, String permission) {
        if (type == null || value == null || role == null || permission == null) return false;
        if ("permission".equals(type)) {
            return ROLES.contains(role) && permission.matches("[A-Z_]{2,32}")
                    && ("ALLOW".equals(value) || "DENY".equals(value));
        }
        if (!role.isEmpty() || !permission.isEmpty()) return false;
        if ("open".equals(type)) return "yes".equals(value) || "no".equals(value);
        if (!"chat".equals(type) && !"description".equals(type)) return false;
        return !value.trim().isEmpty() && value.length() <= ("chat".equals(type) ? 180 : 90)
                && !value.trim().startsWith("/") && !value.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}§%<>].*")
                && !value.matches("(?i).*&[0-9a-fklmnorx].*");
    }
}
