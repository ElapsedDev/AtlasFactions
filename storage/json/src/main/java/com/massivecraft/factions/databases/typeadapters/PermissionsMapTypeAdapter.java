package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PermissionsMapTypeAdapter implements JsonDeserializer<Map<Permissable, Map<PermissableAction, Access>>> {

    @Override
    public Map<Permissable, Map<PermissableAction, Access>> deserialize(
            JsonElement json,
            Type type,
            JsonDeserializationContext context
    ) throws JsonParseException {

        try {
            JsonObject object = json.getAsJsonObject();
            if (object == null) {
                return null;
            }

            Map<Permissable, Map<PermissableAction, Access>> permissionsMap = new ConcurrentHashMap<>();

            // Top level is Relation
            for (Map.Entry<String, JsonElement> permissionEntry : object.entrySet()) {
                Permissable permissable = getPermissable(permissionEntry.getKey());

                if (permissable == null) {
                    continue;
                }

                // Second level is the map between action -> access
                Map<PermissableAction, Access> accessMap = new HashMap<>();
                for (Map.Entry<String, JsonElement> accessEntry
                        : permissionEntry.getValue().getAsJsonObject().entrySet()) {
                    PermissableAction permissableAction = PermissableAction.fromString(accessEntry.getKey());
                    Access access;
                    try {
                        access = Access.fromString(accessEntry.getValue().getAsString());
                    } catch (Exception ignored) {
                        access = Access.DENY;
                    }
                    accessMap.put(permissableAction, access);
                }
                permissionsMap.put(permissable, accessMap);
            }

            return permissionsMap;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize faction permissions. The invalid map will be ignored.",
                    exception
            );
            return null;
        }
    }

    private Permissable getPermissable(String name) {
        String uppercaseName = name.toUpperCase();

        // Uppercase values are current enum names; other values may be legacy translations.
        if (name.equals(uppercaseName)) {
            Role role = Role.fromString(uppercaseName);
            if (role != null) return role;

            return Relation.fromString(uppercaseName);
        }

        if (name.equals(TL.ROLE_RECRUIT.toString())) return Role.RECRUIT;
        if (name.equals(TL.ROLE_NORMAL.toString())) return Role.NORMAL;
        if (name.equals(TL.ROLE_MODERATOR.toString())) return Role.MODERATOR;

        // Legacy "member" represented a relation, not a role.
        if (name.equals("member")) return null;

        return Relation.fromString(name);
    }
}
