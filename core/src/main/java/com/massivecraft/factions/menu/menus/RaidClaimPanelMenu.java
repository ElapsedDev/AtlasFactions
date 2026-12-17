package com.massivecraft.factions.menu.menus;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.ClaimAttempt;
import com.massivecraft.factions.structure.RaidClaim;
import com.massivecraft.factions.util.SpiralTask;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.TimeUnit;

/**
 * Created by Peyton on 3/2/2021 8:46 PM.
 */
public class RaidClaimPanelMenu extends Menu {

    private final Player player;
    private final FPlayer fPlayer;
    private final Faction faction;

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

        fillEmpty(XMaterial.GRAY_STAINED_GLASS_PANE.parseItem());

        init();
        menuUpdate(this::init);
    }

    public void init() {
        clearExecutors();
        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        FLocation coordinates = new FLocation(player);
        int amount = Board.getInstance().getRaidClaims(faction).size();
        int radius = settings.getRaidClaimRadius();
        long seconds = Math.max(1L, settings.getRaidClaimDurationSeconds());
        Refactor[] placeholders = {
                new Refactor("<cost>", 0),
                new Refactor("<remaining>", Math.max(0, limit() - amount)),
                new Refactor("<seconds>", seconds),
                new Refactor("<radius>", radius),
                new Refactor("<x>", coordinates.getX()),
                new Refactor("<z>", coordinates.getZ()),
                new Refactor("<world>", coordinates.getWorldName())
        };

        ItemLibrary items = ItemLibrary.getInstance();
        setItem(settings.getRaidClaimInformationSlot(), items.create(ItemIcons.RAID_INFORMATION, placeholders));
        setItem(settings.getRaidClaimPurchaseSlot(), items.create(ItemIcons.RAID_CLAIM, placeholders), event -> {
            if (!canContinue() || settings != AtlasConfig.getInstance().getMenu()
                    || !coordinates.equals(new FLocation(player))) return;
            if (atLimit()) {
                TL.COMMAND_RAID_CLAIM_LIMIT.send(fPlayer, new Refactor("<max>", limit()));
                return;
            }

            long createdAt = GameTime.millis();
            long duration = TimeUnit.SECONDS.toMillis(seconds);
            long expiresAt = createdAt + Math.min(duration, Long.MAX_VALUE - createdAt);

            new SpiralTask(coordinates, radius) {

                private int amountClaimed;

                @Override
                public boolean work() {
                    if (!canContinue() || settings != AtlasConfig.getInstance().getMenu()
                            || GameTime.millis() >= expiresAt) return false;

                    if (atLimit()) return false;
                    ClaimAttempt attempt = new ClaimAttempt(fPlayer, faction, currentFLocation());
                    RaidClaim raid = new RaidClaim(faction.getId(), createdAt, expiresAt);
                    if (!attempt.claimRaid(raid, () -> settings == AtlasConfig.getInstance().getMenu()
                            && canContinue() && !atLimit())) return false;
                    amountClaimed++;
                    return true;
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

        ItemStack list = items.create(ItemIcons.RAID_LIST, new Refactor("<amount>", amount));
        setItem(settings.getRaidClaimListSlot(), list, event -> new RaidClaimGridMenu(player).displayMenu());
    }

    private boolean canContinue() {
        if (!FactionsPlugin.getInstance().getTaskScheduler().isOwnedByCurrentThread(player)) return false;
        return player.isOnline() && faction.isNormal() && fPlayer.getFaction() == faction
                && AtlasConfig.getInstance().getFaction().isRaidClaimsCommand()
                && (player.isOp() || fPlayer.isAdminBypassing()
                || faction.getAccess(fPlayer, PermissableAction.RAID_CLAIM) != Access.DENY);
    }

    private boolean atLimit() {
        return Board.getInstance().getRaidClaims(faction).size() >= limit();
    }

    private int limit() {
        return faction.getUpgrade(UpgradeType.RAID_CLAIMS).getExpansion();
    }
}
