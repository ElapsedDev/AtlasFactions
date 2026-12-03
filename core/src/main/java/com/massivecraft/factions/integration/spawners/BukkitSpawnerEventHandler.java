package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.objects.BlockCoordinates;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class BukkitSpawnerEventHandler implements SpawnerEventHandler {

    @Override
    public int adjustEntityStackAmount(Entity entity, int amount) {
        if (entity == null || amount < 1) return Math.max(1, amount);

        Faction faction = Board.getInstance().getFactionAt(new FLocation(entity.getLocation()));
        if (faction == null) return amount;

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.SPAWNER);
        if (upgrade == null || !MathUtility.getRandPercent(upgrade.getChance())) return amount;

        double adjusted = amount * upgrade.getMultiplier();
        if (!Double.isFinite(adjusted) || adjusted < 1.0D) return amount;
        if (adjusted >= Integer.MAX_VALUE) return Integer.MAX_VALUE;

        return (int) adjusted;
    }

    @Override
    public void onSpawnerStack(Block block, EntityType entityType, int amount) {
        if (block == null || entityType == null || amount < 1 || block.getWorld() == null) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(block));
        if (faction == null) return;

        FactionValue factionValue = ValueData.get(faction.getId());
        if (factionValue == null) return;

        BlockCoordinates coordinates = new BlockCoordinates(
                block.getX(),
                block.getY(),
                block.getZ(),
                block.getWorld().getName()
        );
        factionValue.addSpawnerValue(coordinates, entityType, amount);
    }

    @Override
    public void onStackedEntityDeath(
            Entity entity,
            Entity attacker,
            int amount,
            int maximumExperience
    ) {
        if (entity == null || amount < 1) return;

        handleCreeperTnt(entity, amount);
        handleMission(entity, attacker, Math.max(0, maximumExperience));
    }

    private void handleCreeperTnt(Entity entity, int amount) {
        if (entity.getType() != EntityType.CREEPER) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(entity.getLocation()));
        if (faction == null) return;

        if (faction.isWilderness()) {
            dropTnt(entity, amount);
            return;
        }

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.TNT_STORAGE);
        if (upgrade == null) {
            dropTnt(entity, amount);
            return;
        }

        int deposited = Math.min(amount, Math.max(0, upgrade.getExpansion()));
        int remaining = amount - deposited;
        faction.depositTNT(deposited);
        dropTnt(entity, remaining);
    }

    private void dropTnt(Entity entity, int amount) {
        if (amount < 1 || entity.getWorld() == null) return;

        entity.getWorld().dropItem(entity.getLocation(), new ItemStack(Material.TNT, amount));
    }

    private void handleMission(Entity entity, Entity attacker, int maximumExperience) {
        if (!(attacker instanceof Player)) return;

        Player player = (Player) attacker;
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        if (fPlayer == null) return;

        Faction faction = fPlayer.getFaction();
        if (faction == null || faction.getMissionType() == null) return;

        Mission mission = faction.getMissionStatus();
        if (mission == null) return;

        if (faction.getMissionType() == MissionType.EXP_GAINED) {
            mission.increment(1 + maximumExperience);
            updateMission(player, faction, mission);
            return;
        }

        if (faction.getMissionType() != MissionType.ENTITY_KILL
                || mission.getEntityType() != entity.getType()) return;

        mission.increment(1);
        updateMission(player, faction, mission);
    }

    private void updateMission(Player player, Faction faction, Mission mission) {
        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {
            TL.COMMAND_MISSION_FINISH.send(faction);

            if (mission.getCommands() != null) {
                for (String command : mission.getCommands()) {
                    if (command == null || command.trim().isEmpty()) continue;

                    Bukkit.dispatchCommand(
                            Bukkit.getConsoleSender(),
                            AdvancedMessage.plain(
                                    command,
                                    new Refactor("<faction>", faction.getTag()),
                                    new Refactor("<player>", player.getName())
                            )
                    );
                }
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(
                player,
                TL.COMMAND_MISSION_CONTRIBUTE.toString(
                        new Refactor("<status>", mission.getCurrentStatus()),
                        new Refactor("<required>", mission.getRequiredAmount())
                )
        );
    }
}
