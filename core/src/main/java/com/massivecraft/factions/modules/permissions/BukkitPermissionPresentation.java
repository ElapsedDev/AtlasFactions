package com.massivecraft.factions.modules.permissions;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.spi.PermissionPresentation;
import com.massivecraft.factions.tag.TagResolver;
import org.bukkit.inventory.ItemStack;

public final class BukkitPermissionPresentation implements PermissionPresentation.Provider {

    @Override
    public ItemStack build(Access access) {
        return ItemLibrary.getInstance().create(
                access == Access.ALLOW ? ItemIcons.PERMISSION_ACCESS_ALLOW : ItemIcons.PERMISSION_ACCESS_DENY
        );
    }

    @Override
    public ItemStack build(PermissableAction action, FPlayer fPlayer, Permissable permissable) {
        return ItemLibrary.getInstance().create(
                action,
                value -> replace(action, value, fPlayer, permissable)
        );
    }

    @Override
    public String replace(
            PermissableAction action,
            String value,
            FPlayer fPlayer,
            Permissable permissable
    ) {
        String result = permissable.replacePlaceholders(value, fPlayer);
        result = TagResolver.parsePlain(fPlayer, result);
        result = TagResolver.parsePlain(fPlayer.getFaction(), result);

        String actionName = action.getName().substring(0, 1).toUpperCase() + action.getName().substring(1);
        result = result.replace("<action>", actionName);

        Access access = fPlayer.getFaction().getAccess(permissable, action);
        result = result.replace("<action-access>", access.getName());
        result = result.replace("<action-access-color>", access.getColor().toString());
        return result;
    }
}
