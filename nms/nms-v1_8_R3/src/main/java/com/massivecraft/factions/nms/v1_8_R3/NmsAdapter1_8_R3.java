package com.massivecraft.factions.nms.v1_8_R3;

import com.mojang.authlib.properties.Property;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import net.minecraft.server.v1_8_R3.ChatComponentText;
import net.minecraft.server.v1_8_R3.EnumParticle;
import net.minecraft.server.v1_8_R3.NBTTagCompound;
import net.minecraft.server.v1_8_R3.NBTTagList;
import net.minecraft.server.v1_8_R3.PacketPlayOutChat;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityEquipment;
import net.minecraft.server.v1_8_R3.PacketPlayOutWorldParticles;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public final class NmsAdapter1_8_R3 implements CompatibilityAdapter.Nms {

    @Override
    public void setItemString(ItemStack itemStack, String key, String value) {
        if (itemStack == null) return;

        net.minecraft.server.v1_8_R3.ItemStack nmsItem = CraftItemStack.asNMSCopy(itemStack);
        NBTTagCompound compound = getOrCreateCompound(nmsItem);
        compound.setString(key, value);
        apply(itemStack, nmsItem, compound);
    }

    @Override
    public void setItemInt(ItemStack itemStack, String key, int value) {
        if (itemStack == null) return;

        net.minecraft.server.v1_8_R3.ItemStack nmsItem = CraftItemStack.asNMSCopy(itemStack);
        NBTTagCompound compound = getOrCreateCompound(nmsItem);
        compound.setInt(key, value);
        apply(itemStack, nmsItem, compound);
    }

    @Override
    public void setItemDouble(ItemStack itemStack, String key, double value) {
        if (itemStack == null) return;

        net.minecraft.server.v1_8_R3.ItemStack nmsItem = CraftItemStack.asNMSCopy(itemStack);
        NBTTagCompound compound = getOrCreateCompound(nmsItem);
        compound.setDouble(key, value);
        apply(itemStack, nmsItem, compound);
    }

    @Override
    public boolean hasItemData(ItemStack itemStack, String key) {
        NBTTagCompound compound = getCompound(itemStack);
        return compound != null && compound.hasKey(key);
    }

    @Override
    public void removeItemData(ItemStack itemStack, String key) {
        if (itemStack == null) return;

        net.minecraft.server.v1_8_R3.ItemStack nmsItem = CraftItemStack.asNMSCopy(itemStack);
        NBTTagCompound compound = nmsItem.getTag();
        if (compound == null || !compound.hasKey(key)) return;

        compound.remove(key);
        apply(itemStack, nmsItem, compound);
    }

    @Override
    public int getItemInt(ItemStack itemStack, String key) {
        NBTTagCompound compound = getCompound(itemStack);
        return compound == null ? 0 : compound.getInt(key);
    }

    @Override
    public String getItemString(ItemStack itemStack, String key) {
        NBTTagCompound compound = getCompound(itemStack);
        return compound == null || !compound.hasKey(key) ? null : compound.getString(key);
    }

    @Override
    public double getItemDouble(ItemStack itemStack, String key) {
        NBTTagCompound compound = getCompound(itemStack);
        return compound == null ? 0.0D : compound.getDouble(key);
    }

    @Override
    public boolean supportsActionBar() {
        return true;
    }

    @Override
    public void sendActionBar(Player player, String message) {
        if (!(player instanceof CraftPlayer) || !player.isOnline()) return;

        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(
                new PacketPlayOutChat(new ChatComponentText(message), (byte) 2)
        );
    }

    public static void sendEquipment(Player recipient, Player target, ItemStack item, int slot) {
        if (!(recipient instanceof CraftPlayer) || !recipient.isOnline() || !target.isOnline()
                || recipient.getWorld() != target.getWorld() || !recipient.canSee(target)) return;

        // The tracker uses the 1.8 wire order, from boots (1) to helmet (4).
        ((CraftPlayer) recipient).getHandle().playerConnection.sendPacket(
                new PacketPlayOutEntityEquipment(target.getEntityId(), slot, CraftItemStack.asNMSCopy(item))
        );
    }

    @Override
    public boolean supportsColoredDust() {
        return true;
    }

    @Override
    public void sendColoredDust(List<Player> recipients, Location location, int red, int green,
                                int blue, int amount) {
        PacketPlayOutWorldParticles packet = new PacketPlayOutWorldParticles(
                EnumParticle.REDSTONE,
                true,
                (float) location.getX(),
                (float) location.getY(),
                (float) location.getZ(),
                red == 0 ? Float.MIN_NORMAL : component(red),
                component(green),
                component(blue),
                1.0F,
                0
        );
        int repetitions = Math.max(1, amount);

        for (Player recipient : recipients) {
            if (recipient == null) continue;

            for (int index = 0; index < repetitions; index++) {
                ((CraftPlayer) recipient).getHandle().playerConnection.sendPacket(packet);
            }
        }
    }

    @Override
    public String getPlayerTexture(Player player) {
        if (!(player instanceof CraftPlayer)) return null;

        for (Property property : ((CraftPlayer) player).getProfile().getProperties().get("textures")) {
            String value = property.getValue();
            if (value != null && !value.isEmpty()) return value;
        }

        return null;
    }

    @Override
    public boolean applyPlayerHeadTexture(ItemStack itemStack, String texture) {
        if (itemStack == null || texture == null || texture.isEmpty()) return false;

        net.minecraft.server.v1_8_R3.ItemStack nmsItem = CraftItemStack.asNMSCopy(itemStack);
        NBTTagCompound compound = getOrCreateCompound(nmsItem);
        compound.set("SkullOwner", skullOwner(texture));
        apply(itemStack, nmsItem, compound);
        return true;
    }

    private NBTTagCompound getCompound(ItemStack itemStack) {
        if (itemStack == null) return null;
        return CraftItemStack.asNMSCopy(itemStack).getTag();
    }

    private NBTTagCompound getOrCreateCompound(net.minecraft.server.v1_8_R3.ItemStack nmsItem) {
        NBTTagCompound compound = nmsItem.getTag();
        return compound == null ? new NBTTagCompound() : compound;
    }

    private NBTTagCompound skullOwner(String texture) {
        NBTTagCompound property = new NBTTagCompound();
        property.setString("Value", texture);

        NBTTagList textures = new NBTTagList();
        textures.add(property);

        NBTTagCompound properties = new NBTTagCompound();
        properties.set("textures", textures);

        NBTTagCompound owner = new NBTTagCompound();
        owner.setString("Id", textureId(texture).toString());
        owner.set("Properties", properties);
        return owner;
    }

    private UUID textureId(String texture) {
        return UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8));
    }

    private void apply(ItemStack itemStack, net.minecraft.server.v1_8_R3.ItemStack nmsItem,
                       NBTTagCompound compound) {
        nmsItem.setTag(compound);
        itemStack.setItemMeta(CraftItemStack.asBukkitCopy(nmsItem).getItemMeta());
    }

    private float component(int value) {
        return Math.max(0, Math.min(255, value)) / 255.0F;
    }
}
