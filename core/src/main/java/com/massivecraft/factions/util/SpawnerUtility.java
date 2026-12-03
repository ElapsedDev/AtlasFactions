package com.massivecraft.factions.util;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.compatibility.Compatibility;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.Locale;

@Getter @Setter
public class SpawnerUtility {

    public static ItemStack getSpawner(EntityType type, int amount) {

        ItemStack spawner = XMaterial.SPAWNER.parseItem();

        ItemBuilder dropSpawner = new ItemBuilder(spawner);

        dropSpawner.setAmount(amount);
        String name = type.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        String displayName = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        dropSpawner.setTitle("&e" + displayName + " &fSpawner");

        spawner = dropSpawner.build();

        BlockStateMeta blockStateMeta = (BlockStateMeta) spawner.getItemMeta();
        CreatureSpawner creatureSpawner = (CreatureSpawner) blockStateMeta.getBlockState();

        creatureSpawner.setSpawnedType(type);
        blockStateMeta.setBlockState(creatureSpawner);
        spawner.setItemMeta(blockStateMeta);


        Compatibility.get().setItemString(spawner, "SPAWNER_TYPE", type.name());

        return spawner;
    }

}
