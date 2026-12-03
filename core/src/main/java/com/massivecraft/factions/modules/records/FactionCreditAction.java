package com.massivecraft.factions.modules.records;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionCreditAction implements FactionActionRecord {

    private final String UUID;
    private final int amount;
    private final boolean status;
    private final long date;

    public FactionCreditAction(Player player, int amount, boolean status) {
        this.UUID = player.getUniqueId().toString();
        this.amount = amount;
        this.status = status;
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.BANK;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        ItemStack itemStack = this.status ? XMaterial.LIME_STAINED_GLASS_PANE.parseItem() : XMaterial.RED_STAINED_GLASS_PANE.parseItem();

        return type.createLog(
                itemStack,
                        new Refactor("<player>", player.getName()),
                        new Refactor("<amount>", this.amount),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date)),
                        new Refactor("<status>", this.status ? "&aDeposit" : "&cWithdraw")
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.CREDIT;
    }

}
