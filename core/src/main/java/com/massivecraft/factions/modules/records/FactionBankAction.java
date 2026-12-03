package com.massivecraft.factions.modules.records;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter @Setter
public class FactionBankAction implements FactionActionRecord {

    private Type type;
    private String UUID;
    private boolean status;
    private int amount;
    private Double preciseAmount;
    private long date;

    public FactionBankAction(Player player, int amount, boolean status, Type type) {
        this.UUID = player.getUniqueId().toString();
        this.amount = amount;
        this.status = status;
        this.date = System.currentTimeMillis();
        this.type = type;
    }

    public FactionBankAction(Player player, double amount, boolean status, Type type) {
        this(player, (int) amount, status, type);
        if (amount != this.amount) this.preciseAmount = amount;
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.BANK;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        ItemStack itemStack = this.status ? XMaterial.LIME_STAINED_GLASS_PANE.parseItem() : XMaterial.RED_STAINED_GLASS_PANE.parseItem();

        return type.createLog(
                itemStack,
                        new Refactor("<player>", player.getName()),
                        new Refactor("<amount>", preciseAmount == null ? Integer.toString(amount) : preciseAmount.toString()),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date)),
                        new Refactor("<status>", this.status ? "&aDeposit" : "&cWithdraw"),
                        new Refactor("<type>", this.type.name())
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.BANK;
    }

    public enum Type {
        EXP,
        MONEY,
        TNT
    }
}
