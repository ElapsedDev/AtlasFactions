package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.*;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.structure.RaidClaim;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.SpiralTask;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.TimeUnit;

/**
 * Created by Peyton on 3/2/2021 8:46 PM.
 */
public class RaidClaimPanelMenu extends Menu {

    private Player player;
    private FPlayer fPlayer;
    private Faction faction;

    private int raidClaimAmount = 0;
    private int radius;
    private int cost;

    private transient FLocation coordinates;

    public RaidClaimPanelMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getRaidClaimTitle(),
                AtlasConfig.getInstance().getMenu().getRaidClaimRows(),
                MenuType.RAID_CLAIMS
        );
        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();
        this.radius = AtlasConfig.getInstance().getMenu().getRaidClaimRadius();
        this.cost = AtlasConfig.getInstance().getMenu().getRaidClaimCost();
        this.faction = fPlayer.getFaction();

        this.coordinates = new FLocation(this.player);
        this.raidClaimAmount = Board.getInstance().getRaidClaims(this.faction).size();

        fillEmpty(XMaterial.GRAY_STAINED_GLASS_PANE.parseItem());

        init();
        menuUpdate(this::init);
    }

    public void init() {
        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        this.radius = settings.getRaidClaimRadius();
        this.cost = settings.getRaidClaimCost();

        ItemStack information = ItemLibrary.getInstance().create(
                ItemIcons.RAID_INFORMATION,
                        new Refactor("<cost>", this.cost),
                        new Refactor("<radius>", this.radius),
                        new Refactor("<x>", this.coordinates.getX()),
                        new Refactor("<z>", this.coordinates.getZ()),
                        new Refactor("<world>", this.coordinates.getWorldName())
        );

        setItem(settings.getRaidClaimInformationSlot(), information, event -> {
        });

        ItemStack raidClaim = ItemLibrary.getInstance().create(
                ItemIcons.RAID_CLAIM,
                        new Refactor("<cost>", this.cost),
                        new Refactor("<radius>", this.radius),
                        new Refactor("<x>", this.coordinates.getX()),
                        new Refactor("<z>", this.coordinates.getZ()),
                        new Refactor("<world>", this.coordinates.getWorldName())
        );

        setItem(settings.getRaidClaimPurchaseSlot(), raidClaim, event -> {

            if (raidClaimAmount >= faction.getUpgrade(UpgradeType.RAID_CLAIMS).getExpansion()) {
                TL.COMMAND_RAID_CLAIM_LIMIT.send(fPlayer);
                return;
            }

            long createdAt = System.currentTimeMillis();
            long duration = TimeUnit.SECONDS.toMillis(Math.max(
                    1L,
                    settings.getRaidClaimDurationSeconds()
            ));
            long expiresAt = createdAt + duration;

            new SpiralTask(new FLocation(player), radius) {

                int amountClaimed = 0;

                @Override
                public boolean work() {
                    boolean success = fPlayer.attemptClaim(faction, new FLocation(this.currentLocation()), true, true);

                    if (success) {
                        FLocation claimedLocation = this.currentFLocation();
                        Board.getInstance().setRaidClaim(
                                claimedLocation,
                                new RaidClaim(fPlayer.getFactionId(), createdAt, expiresAt)
                        );
                        amountClaimed++;
                        raidClaimAmount++;
                        return true;
                    } else {

                        this.stop();
                        return false;
                    }
                }

                @Override
                public void onFinish() {
                    if (amountClaimed >= 1) {
                        Board.getInstance().save(false);
                        TL.COMMAND_RAID_CLAIM_CREATED.send(player,
                                new Refactor("<x>", coordinates.getX()),
                                new Refactor("<z>", coordinates.getZ()),
                                new Refactor("<world>", coordinates.getWorldName()),
                                new Refactor("<amount>", amountClaimed));
                    }
                }
            };

        });


        ItemStack listofclaims = ItemLibrary.getInstance().create(
                ItemIcons.RAID_LIST,
                new Refactor("<amount>", this.raidClaimAmount)
        );

        setItem(settings.getRaidClaimListSlot(), listofclaims, event -> {
            // Make a new menu with pages
            // Code....
            new RaidClaimGridMenu(player).displayMenu();
        });
    }
}
