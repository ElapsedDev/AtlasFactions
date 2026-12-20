package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.shields.CmdShield;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.util.Times;
import com.massivecraft.factions.modules.records.FactionShieldAction;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.Date;

public class ShieldMenu extends Menu {

    private final Player player;
    private final Faction faction;

    public ShieldMenu(Player player) {
        super(player, "Faction Shield", 6, MenuType.SHIELDS);

        this.player = player;
        this.faction = FPlayers.getInstance().getByPlayer(player).getFaction();

        init();
        menuUpdate(this::init);
    }

    private boolean canChangeShield() {
        AtlasConfig config = AtlasConfig.getInstance();
        CommandContext context = new CommandContext(player, Collections.emptyList(), "shield");
        CmdShield command = FactionsPlugin.getInstance().getBaseCommand().cmdShield;
        if (!config.getMenu().isShieldsEnabled() || !config.getFaction().isFactionShieldsCommand()
                || context.faction != faction || !command.isEnabled(context)
                || !command.requirements.computeRequirements(context, true)) return false;
        if (config.getFaction().isShieldLock()) return true;
        TL.COMMAND_SHIELD_LOCK_FAIL.send(player);
        return false;
    }

    public void init() {
        long pendingTime = AtlasConfig.getInstance().getMenu().getShieldPendingTime();

        if (FPlayers.getInstance().getByPlayer(player).getFaction() != faction) return;

        Date date = new Date(GameTime.millis());

        int duration = faction.getUpgrade(UpgradeType.SHIELD_TIME).getExpansion();

        for (int i = 0; i < 24; i++) {

            Times start = Times.fromMilitaryHour(i);
            Times end = Times.addHours(i, duration);
            Times time = Times.fromMilitaryHour(date.getHours());

            ItemStack itemStack;

            if (faction.isBetweenShieldTime(i) && (faction.getShieldStart() != -1 || faction.getPendingShieldStart() != -1)) {

                if (faction.isShieldPending()) {
                    itemStack = ItemLibrary.getInstance().create(
                            ItemIcons.SHIELD_PENDING,
                                    new Refactor("<start>", start.getHour12()),
                                    new Refactor("<start-marker>", start.getMeridiem()),
                                    new Refactor("<end>", end.getHour12()),
                                    new Refactor("<end-marker>", end.getMeridiem()),
                                    new Refactor("<time-hour>", time.getHour12()),
                                    new Refactor("<time-secs>", date.getSeconds()),
                                    new Refactor("<time-minutes>", date.getMinutes()),
                                    new Refactor("<time-marker>", time.getMeridiem()),
                                    new Refactor("<duration>", duration)
                    );
                } else {
                    itemStack = ItemLibrary.getInstance().create(
                            ItemIcons.SHIELD_SET,
                                    new Refactor("<start>", start.getHour12()),
                                    new Refactor("<start-marker>", start.getMeridiem()),
                                    new Refactor("<end>", end.getHour12()),
                                    new Refactor("<end-marker>", end.getMeridiem()),
                                    new Refactor("<time-hour>", time.getHour12()),
                                    new Refactor("<time-secs>", date.getSeconds()),
                                    new Refactor("<time-minutes>", date.getMinutes()),
                                    new Refactor("<time-marker>", time.getMeridiem()),
                                    new Refactor("<duration>", duration),
                                    new Refactor("<status>", faction.isShieldActive() ? "&aEnabled" : "&cDisabled")
                    );
                }
            } else {
                itemStack = ItemLibrary.getInstance().create(
                        ItemIcons.SHIELD_SHOWCASE,
                                new Refactor("<start>", start.getHour12()),
                                new Refactor("<start-marker>", start.getMeridiem()),
                                new Refactor("<end>", end.getHour12()),
                                new Refactor("<end-marker>", end.getMeridiem()),
                                new Refactor("<time-hour>", time.getHour12()),
                                new Refactor("<time-secs>", date.getSeconds()),
                                new Refactor("<time-minutes>", date.getMinutes()),
                                new Refactor("<time-marker>", time.getMeridiem()),
                                new Refactor("<duration>", duration),
                                new Refactor("<time-left>", Times.getDurationBreakdown(
                                        pendingTime - (GameTime.millis() - faction.getShieldCreation())))
                );
            }


            setItem(i, itemStack, event -> {

                ItemStack confirm = ItemLibrary.getInstance().create(
                        ItemIcons.SHIELD_CONFIRM,
                                new Refactor("<start>", start.getHour12()),
                                new Refactor("<start-marker>", start.getMeridiem()),
                                new Refactor("<end>", end.getHour12()),
                                new Refactor("<end-marker>", end.getMeridiem()),
                                new Refactor("<time-hour>", time.getHour12()),
                                new Refactor("<time-secs>", date.getSeconds()),
                                new Refactor("<time-minutes>", date.getMinutes()),
                                new Refactor("<time-marker>", time.getMeridiem()),
                                new Refactor("<duration>", duration)
                );

                new ConfirmMenu(player, confirm, () -> {
                    if (!canChangeShield()) return;
                    faction.setShieldStart(-1);
                    faction.setShieldEnd(-1);
                    faction.setPendingShieldStart(start.getHour24());
                    faction.setPendingShieldEnd(end.getHour24());
                    faction.setShieldCreation(GameTime.millis());
                    new ShieldMenu(player).displayMenu();

                    Records.getInstance().addRecord(faction, FactionAction.SHIELD, new FactionShieldAction(player, start.getHour24(), end.getHour24()));
                }).displayMenu();
            });
        }

        ItemStack shieldInfo;

        // Shield Info

        if (faction.getPendingShieldStart() != -1 && faction.isShieldPending()) {
            Times start = Times.fromMilitaryHour(faction.getPendingShieldStart());
            Times end = Times.fromMilitaryHour(faction.getPendingShieldEnd());

            shieldInfo = ItemLibrary.getInstance().create(
                    ItemIcons.SHIELD_INFORMATION_PENDING,
                            new Refactor("<start>", start.getHour12()),
                            new Refactor("<start-marker>", start.getMeridiem()),
                            new Refactor("<end>", end.getHour12()),
                            new Refactor("<end-marker>", end.getMeridiem()),
                            new Refactor("<duration>", duration),
                            new Refactor("<time-left>", Times.getDurationBreakdown(
                                    pendingTime - (GameTime.millis() - faction.getShieldCreation())))
            );
        } else {
            shieldInfo = ItemLibrary.getInstance().create(ItemIcons.SHIELD_INFORMATION_NONE);
        }

        setItem(AtlasConfig.getInstance().getMenu().getShieldInformationSlot(), shieldInfo);

        // Shield-Disable
        ItemStack shieldDisable = ItemLibrary.getInstance().create(ItemIcons.SHIELD_DISABLE);
        setItem(AtlasConfig.getInstance().getMenu().getShieldDisableSlot(), shieldDisable, event -> {

            new ConfirmMenu(player, shieldDisable, () -> {
                if (!canChangeShield()) return;
                faction.setShieldStart(-1);
                faction.setShieldEnd(-1);
                faction.setPendingShieldEnd(-1);
                faction.setPendingShieldStart(-1);
                new ShieldMenu(player).displayMenu();
            }).displayMenu();
        });
    }
}
