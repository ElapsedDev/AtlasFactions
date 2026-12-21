package com.massivecraft.factions.tasks;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.modules.duties.Duties;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;

public class MessageReminders implements Runnable {

    @Override
    public void run() {

        DutySettings duties = AtlasConfig.getInstance().getDuties();
        if (duties.isEnabled() && !FactionsPlugin.getInstance().isLocked()
                && (duties.getReminderMinutes() > 0 || duties.getInactiveDays() > 0)) {
            long now = GameTime.millis();
            for (Faction faction : Factions.getInstance().getAllFactions()) {
                if (faction instanceof MemoryFaction && faction.isNormal()) {
                    Duties.remind((MemoryFaction) faction, duties, now);
                }
            }
        }

        if (!AtlasConfig.getInstance().getFaction().isBaseRegionCommand()
                || !AtlasConfig.getInstance().getFaction().isBaseRegionNotification()) return;

        TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction.isSystemFaction()) continue;

            Region base = faction.getBaseRegion();
            if (base != null && !base.isEmpty()) continue;

            for (FPlayer fPlayer : faction.getFPlayersWhereOnline(true)) {
                Player player = fPlayer.getPlayer();
                if (player == null) continue;

                scheduler.runForEntity(
                        "base-region-reminder-" + player.getUniqueId(),
                        player,
                        () -> TL.message(fPlayer, AtlasConfig.getInstance().getFaction().getBaseRegionNotificationMessage())
                );
            }
        }
    }
}
