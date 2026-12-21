package com.massivecraft.factions.modules.records;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.menu.menus.PermissionMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionPermissionAction implements FactionActionRecord {

    private final String UUID, role, permission, access;
    private final long date;

    public FactionPermissionAction(Player player, PermissionMenu.SpecialType role, PermissableAction permission, Access access) {
        this(player.getUniqueId(), role, permission, access);
    }

    public FactionPermissionAction(java.util.UUID playerId, PermissionMenu.SpecialType role,
                                   PermissableAction permission, Access access) {
        this.UUID = playerId.toString();
        this.role = role.name();
        this.permission = permission.getName().toUpperCase();
        this.access = access.getName();
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.PERMISSION;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        Access access = Access.fromString(this.access);

        ItemStack itemStack = access == Access.ALLOW ? XMaterial.LIME_STAINED_GLASS_PANE.parseItem() : XMaterial.RED_STAINED_GLASS_PANE.parseItem();

        return type.createLog(
                itemStack,
                        new Refactor("<player>", player.getName()),
                        new Refactor("<access>", access.getName()),
                        new Refactor("<permission>", permission),
                        new Refactor("<role>", role),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.PERMISSION;
    }

}
