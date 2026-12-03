package com.massivecraft.factions.modules.records;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionSpawnerAction implements FactionActionRecord {

    private final String UUID, entityType;
    private final boolean status;
    private final long date;
    private final Location location;

    public FactionSpawnerAction(Player player, boolean status, Location location, EntityType entityType) {
        this.UUID = player.getUniqueId().toString();
        this.status = status;
        this.date = System.currentTimeMillis();
        this.location = location;
        this.entityType = entityType.name();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.SPAWNER;
        OfflinePlayer player =  Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        ItemStack itemStack = this.status ? XMaterial.LIME_STAINED_GLASS_PANE.parseItem() : XMaterial.RED_STAINED_GLASS_PANE.parseItem();

        return type.createLog(
                itemStack,
                        new Refactor("<player>", player.getName()),
                        new Refactor("<status>", status ? "Placed" : "Mined"),
                        new Refactor("<x>", this.location.getBlockX()),
                        new Refactor("<y>", this.location.getBlockY()),
                        new Refactor("<z>", this.location.getBlockZ()),
                        new Refactor("<world>", this.location.getWorld().getName()),
                        new Refactor("<entity>", this.entityType),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.SPAWNER;
    }

}
