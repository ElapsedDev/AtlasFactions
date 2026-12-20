package com.massivecraft.factions.menu.menus;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.RaidTimer;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

public class RaidControlMenu extends Menu {

    private final Player player;

    public RaidControlMenu(Player player) {
        super(player, "Raid Control", 6, MenuType.RAID_CONTROL);

        this.player = player;
        init();
        menuUpdate(this::init);
    }

    public void init() {

        int counter = 0;
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        long now = GameTime.millis();
        clearExecutors();
        getInventory().clear();
        if (!settings.isEnabled()) return;
        for (Faction faction : Factions.getInstance().getAllFactions()) {
            if (counter >= getInventory().getSize()) break;
            Optional<RaidTimer> timer;
            Faction defender;
            long startedAt;
            synchronized (Factions.getInstance()) {
                defender = faction.getRaiding();
                timer = RaidTimer.forPair(settings, faction, defender, now);
                if (!timer.isPresent()) continue;
                startedAt = defender.getRaidTimer();
            }

            ItemStack itemBuilder = ItemLibrary.getInstance().create(
                    ItemIcons.RAID_CONTROL,
                    new Refactor("<raider>", faction.getTag()),
                    new Refactor("<victim>", defender.getTag()),
                    new Refactor("<time-left>", Times.getDurationBreakdown(timer.get().getRemainingMillis())),
                    new Refactor("<phase>", timer.get().getPhase().getName())
            );

            setItem(counter, itemBuilder, event -> {
                if (!player.isOnline() || (!player.isOp() && !Permission.BYPASS.has(player)
                        && !FPlayers.getInstance().getByPlayer(player).isAdminBypassing())) return;
                RaidSettings current = AtlasConfig.getInstance().getRaid();
                if (!current.isEnabled()) return;
                synchronized (Factions.getInstance()) {
                    if (defender.getRaidTimer() != startedAt
                            || !RaidTimer.forPair(current, faction, defender, GameTime.millis()).isPresent()) return;
                    defender.endRaidTimer();
                }

                Refactor victim = new Refactor("<victim>", defender.getTag());
                TL.message(faction, current.getEndMessages(), victim);
                TL.message(defender, current.getEndMessages(), victim);
                TL.COMMAND_RAIDCONTROL_DISABLED.send(player,
                        new Refactor("<faction>", defender.getTag()),
                        new Refactor("<raider>", faction.getTag()));
            });

            counter++;
        }

        fillEmptyBypass(XMaterial.GRAY_STAINED_GLASS_PANE.parseItem());
    }

}
