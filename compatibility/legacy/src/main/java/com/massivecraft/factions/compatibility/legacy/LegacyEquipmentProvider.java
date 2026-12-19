package com.massivecraft.factions.compatibility.legacy;

import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.nms.v1_8_R3.NmsAdapter1_8_R3;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class LegacyEquipmentProvider implements PlatformProvider, PlatformRuntime.EquipmentSender {

    @Override
    public String getId() {
        return "legacy-equipment-v1_8_R3";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null && version.getMajor() == 1 && version.getMinor() == 8
                && "v1_8_R3".equals(environment.getNmsRevision());
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment, PlatformRuntime.Builder builder) {
        builder.useEquipmentSender(this, "direct NMS equipment packets v1_8_R3", this);
    }

    @Override
    public boolean requiresOwnerThread() {
        // Visibility checks and CraftItemStack conversion belong on the Bukkit thread.
        return true;
    }

    @Override
    public void send(Player recipient, Player target, ItemStack itemStack, int armorSlot) {
        NmsAdapter1_8_R3.sendEquipment(recipient, target, itemStack, armorSlot);
    }
}
