package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.elapsed.objects.FlyParticle;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

public class FlyParticleMenu extends Menu {


    FPlayer fPlayer;
    int page;

    public FlyParticleMenu(Player player) {
        super(player, "Fly Particles", 6, MenuType.FLY_PARTICLES);

        this.fPlayer = FPlayers.getInstance().getByPlayer(player);

        menuUpdate(() -> {});

        ItemStack PREVIOUS_BUTTON = ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = ItemLibrary.getInstance().create(ItemIcons.NO_PAGE);
        ItemStack DISABLE = ItemLibrary.getInstance().create(ItemIcons.FLY_PARTICLE_DISABLE);

        setItem(47, PREVIOUS_BUTTON, event -> {
            if (page > 0) {
                page--;
                return;
            }

            setItem(47, ERROR);
            restoreItemLater(47, PREVIOUS_BUTTON);
        });


        setItem(51, NEXT_BUTTON, event -> {
            if (getMaxPages() > 0) {
                page++;
                return;
            }

            setItem(51, ERROR);
            restoreItemLater(51, NEXT_BUTTON);
        });

        setItem(49, DISABLE, event -> {
            fPlayer.setFlyParticleEnabled(false);
            TL.COMMAND_FLY_PARTICLES_DISABLED.send(fPlayer);
        });

        init();
    }

    public void init() {

        Set<FlyParticle> particles = AtlasConfig.getInstance().getFly().getParticles();
        MenuPage pages = MathUtility.getPageNumber(particles.size(), page, 45);

        int slotCount = 0;
        int count = 0;

        for (FlyParticle particle : particles) {

            count++;

            if (pages.getStart() > count || pages.getEnd() < count) continue;

            setItem(slotCount, particle.getItem(), event -> {
                fPlayer.setFlyParticle(particle.getColor());
                fPlayer.setFlyParticleEnabled(true);
                TL.COMMAND_FLY_PARTICLES_ENABLED.send(
                        fPlayer,
                        new Refactor("<color>", particle.getItem().getItemMeta().getDisplayName())
                );
            });

            slotCount++;
        }

        for (int i = 0; i < 45; i++) {
            if (this.executors.containsKey(i)) continue;

            setItem(i, getFillItem());
        }

    }

    private ItemStack getFillItem() {
        return ItemLibrary.getInstance().create(ItemIcons.FLY_PARTICLE_FILL);
    }

    private int round(double d) { // 0.6
        int i = (int) d; // 0
        double result = d - (double) i; // 0.6
        if (result > 0.0 && result < 0.5) { // 0.6
            return d < 0 ? -(i + 1) : i + 1;
        } else {
            return d < 0 ? -i : i;
        }
    }

    private int getMaxPages() {
        return round(AtlasConfig.getInstance().getFly().getParticles().size() / 52);
    }

}
