package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import lombok.Getter;
import org.bukkit.inventory.ItemStack;

public enum FactionAction {

    BANK(FactionBankAction.class),
    INVITE(FactionInviteAction.class),
    ROTATION(FactionRotationAction.class),
    CLAIM(FactionClaimAction.class),
    PERMISSION(FactionPermissionAction.class),
    CHEST(FactionChestAction.class),
    ROLE(FactionRotationAction.class),
    SPAWNER(FactionSpawnerAction.class),
    TNT(FactionTNTAction.class),
    DRAIN(FactionDrainAction.class),
    CREDIT(FactionCreditAction.class),
    RAID(FactionRaidAction.class),
    SHIELD(FactionShieldAction.class);

    @Getter
    private final String path;
    @Getter
    private final ItemKey panelItem;
    @Getter
    private final ItemKey logItem;

    private final Class<? extends FactionActionRecord> recordClass;

    FactionAction(Class<? extends FactionActionRecord> recordClass) {
        this.recordClass = recordClass;
        this.path = "log-settings." + this.name();
        this.panelItem = ItemKey.of(path + ".panel");
        this.logItem = ItemKey.of(path + ".log-item");
    }

    public Class<? extends FactionActionRecord> getRecordClass() {
        return recordClass;
    }

    public ItemStack createLog(Refactor... placeholders) {
        return ItemLibrary.getInstance().create(logItem, placeholders);
    }

    public ItemStack createLog(ItemStack base, Refactor... placeholders) {
        return ItemLibrary.getInstance().create(logItem, base, placeholders);
    }

    public ItemStack createPanel(Refactor... placeholders) {
        return ItemLibrary.getInstance().create(panelItem, placeholders);
    }
}
