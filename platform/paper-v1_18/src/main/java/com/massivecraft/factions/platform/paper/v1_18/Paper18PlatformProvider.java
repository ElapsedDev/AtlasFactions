package com.massivecraft.factions.platform.paper.v1_18;

import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.platform.paper.PaperServerLineage;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class Paper18PlatformProvider implements PlatformProvider {

    @Override
    public String getId() {
        return "paper-equipment-v1_18";
    }

    @Override
    public int getPriority() {
        return 110;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null
                && version.isAtLeast(1, 18, 0)
                && PaperServerLineage.supports(environment);
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment,
                          PlatformRuntime.Builder builder) {
        builder.useEquipmentSender(
                this,
                "direct Paper 1.18+ equipment change packets",
                new PlatformRuntime.EquipmentSender() {
                    @Override
                    public void send(Player recipient, Player target, ItemStack itemStack,
                                     int armorSlot) {
                        recipient.sendEquipmentChange(target, slot(armorSlot), itemStack);
                    }
                }
        );
    }

    private EquipmentSlot slot(int armorSlot) {
        switch (armorSlot) {
            case 1:
                return EquipmentSlot.FEET;
            case 2:
                return EquipmentSlot.LEGS;
            case 3:
                return EquipmentSlot.CHEST;
            case 4:
                return EquipmentSlot.HEAD;
            default:
                return EquipmentSlot.HAND;
        }
    }
}
