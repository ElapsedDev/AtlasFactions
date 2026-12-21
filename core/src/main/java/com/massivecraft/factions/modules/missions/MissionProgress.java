package com.massivecraft.factions.modules.missions;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.duties.Duties;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import lombok.Value;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Level;

public final class MissionProgress {

    private MissionProgress() {
    }

    public static boolean contribute(Player player, MissionType type, int amount) {
        return contribute(player, type, amount, mission -> true);
    }

    public static boolean contribute(Player player, MissionType type, int amount, Predicate<Mission> matches) {
        return contribute(player, type, amount, matches, null, null);
    }

    public static boolean contribute(Player player, MissionType type, int amount, Predicate<Mission> matches,
                                     ProgressSource source, FPlayer victim) {
        if (amount <= 0) return false;
        FPlayer member = FPlayers.getInstance().getByPlayer(player);
        if (member == null || !member.hasFaction()) return false;

        Faction faction = member.getFaction();
        // A source event such as fishing can still count toward quests when missions are paused.
        Mission mission = AtlasConfig.getInstance().getFaction().isMissionsCommand() ? faction.getMissionStatus() : null;
        Contribution credit = null;
        Runnable dutyNotice = null;
        Runnable notification = null;
        if (mission != null && mission.getType() == type && matches.test(mission)) {
            synchronized (faction) {
                if (member.getFaction() != faction) return false;
                long now = GameTime.millis();
                credit = advance(faction, mission, type, amount);
                if (credit != null) {
                    MemberActivity.record(faction, member.getId(), member.isAlt(), ActivityMetric.MISSIONS,
                            credit.accepted, now);
                    Map<ProgressSource, Integer> credits = Progression.missionCredits(credit.accepted, credit.complete);
                    dutyNotice = Duties.credit(faction, member, Duty.Kind.MISSIONS, credit.accepted, now, credits);
                    notification = Progression.creditAction(faction, member, source, victim, credits, now);
                }
            }
        }
        if (credit == null) {
            if (source != null) Progression.recordAction(faction, member, source, victim, 0, false);
            return false;
        }

        if (dutyNotice != null) dutyNotice.run();
        if (notification != null) notification.run();
        if (credit.complete) {
            TL.COMMAND_MISSION_FINISH.send(faction);
            reward(player, faction, mission);
        }
        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(
                new Refactor("<status>", credit.progress), new Refactor("<required>", mission.getRequiredAmount())));
        return true;
    }

    // The caller holds the faction lock through the matching duty and progression updates.
    private static Contribution advance(Faction faction, Mission mission, MissionType type, int amount) {
        if (mission != faction.getMissionStatus() || faction.getMissionType() != type) return null;
        int remaining = mission.getRequiredAmount() - mission.getCurrentStatus();
        if (remaining <= 0) return null;
        int accepted = Math.min(remaining, amount);
        mission.increment(accepted);
        int progress = mission.getCurrentStatus();
        boolean complete = progress == mission.getRequiredAmount();
        if (complete) {
            // Reward commands can synchronously trigger another contribution.
            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }
        return new Contribution(accepted, progress, complete);
    }

    @Value
    private static class Contribution {
        int accepted;
        int progress;
        boolean complete;
    }

    private static void reward(Player player, Faction faction, Mission mission) {
        if (mission.getCommands() == null) return;

        for (String command : mission.getCommands()) {
            if (command == null || command.trim().isEmpty()) continue;

            String resolved = AdvancedMessage.plain(command, new Refactor("<faction>", faction.getTag()),
                    new Refactor("<player>", player.getName()));
            String context = "Mission " + mission.getId() + " reward for faction " + faction.getId()
                    + " and player " + player.getUniqueId();
            try {
                if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved)) {
                    TL.print(Level.WARNING, context + " was rejected. Check the reward configuration.");
                }
            } catch (RuntimeException failure) {
                TL.print(Level.SEVERE, context + " needs delivery review (" + failure.getClass().getSimpleName() + ").");
            }
        }
    }
}
