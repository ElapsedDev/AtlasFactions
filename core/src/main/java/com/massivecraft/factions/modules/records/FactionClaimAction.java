package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.FLocation;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Getter
public class FactionClaimAction implements FactionActionRecord {

    private final String UUID;
    private final boolean status;
    private final Set<FLocation> claims;
    private final long date;

    public FactionClaimAction(Player player, boolean status) {
        this.claims = new HashSet<>();
        this.UUID = player.getUniqueId().toString();
        this.status = status;
        this.date = System.currentTimeMillis();
    }

    public FactionClaimAction(Player player, boolean status, Set<FLocation> fLocations) {
        this.claims = new HashSet<>();
        this.UUID = player.getUniqueId().toString();
        this.status = status;
        this.date = System.currentTimeMillis();
        this.claims.addAll(fLocations);
    }

    public FactionClaimAction(Player player, boolean status, FLocation... fLocations) {
        this.claims = new HashSet<>();
        this.UUID = player.getUniqueId().toString();
        this.status = status;
        this.date = System.currentTimeMillis();
        this.claims.addAll(Arrays.asList(fLocations));
    }


    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.CLAIM;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        ItemStack itemStack = this.status ? XMaterial.LIME_STAINED_GLASS_PANE.parseItem() : XMaterial.RED_STAINED_GLASS_PANE.parseItem();

        return type.createLog(
                itemStack,
                        new Refactor("<player>", player.getName()),
                        new Refactor("<amount>", this.claims.size() == 0 ? "All" : String.valueOf(this.claims.size())),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date)),
                        new Refactor("<status>", this.status ? "&aClaimed" : "&cUnclaimed")
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.CLAIM;
    }

}
