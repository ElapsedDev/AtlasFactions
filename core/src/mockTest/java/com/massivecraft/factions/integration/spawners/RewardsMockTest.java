package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.menu.menus.FactionShop;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.missions.listeners.MissionBukkitListener;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFaction;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RewardsMockTest {

    private final MissionBukkitListener listener = new MissionBukkitListener();
    private ServerMock server;
    private FactionsPlugin plugin;
    private Faction faction;
    private PlayerMock player;
    private boolean rejectNextDispatch;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock(new ServerMock() {
            @Override
            public boolean dispatchCommand(CommandSender sender, String command) {
                if (rejectNextDispatch) {
                    rejectNextDispatch = false;
                    return false;
                }
                // ServerMock forwards Command.execute's boolean. Real servers use SimpleCommandMap.
                return getCommandMap().dispatch(sender, command);
            }
        });
        plugin = MockBukkit.load(FactionsPlugin.class);
        player = server.addPlayer("River");
        faction = Factions.getInstance().createFaction();
        faction.setTag("Sky");
        FPlayers.getInstance().getByPlayer(player).setFaction(faction, false);
        faction.addPoints(20);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void stackedCreeperRewardsOnlyFillFreeVaultSpaceAndDropTheRest() {
        Board.getInstance().setFactionAt(faction, new FLocation(player));
        int capacity = faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion();
        assertTrue(capacity > 5);
        faction.depositTNT(capacity - 5);
        Creeper creeper = player.getWorld().spawn(player.getLocation(), Creeper.class);
        BukkitSpawnerEventHandler handler = new BukkitSpawnerEventHandler();
        handler.onStackedEntityDeath(creeper, null, 10, 0);
        assertEquals(capacity, faction.getTNT());
        assertEquals(5, droppedTnt());
        handler.onStackedEntityDeath(creeper, null, 7, 0);
        assertEquals(capacity, faction.getTNT());
        assertEquals(12, droppedTnt());
    }

    @Test
    void aReducedVaultLimitPreservesExistingTntAndDropsAllNewRewards() {
        Board.getInstance().setFactionAt(faction, new FLocation(player));
        long balance = faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion() + 10L;
        faction.depositTNT(balance);
        Creeper creeper = player.getWorld().spawn(player.getLocation(), Creeper.class);
        new BukkitSpawnerEventHandler().onStackedEntityDeath(creeper, null, 10, 0);
        assertEquals(balance, faction.getTNT());
        assertEquals(10, droppedTnt());
    }

    @Test
    void disabledTntVaultDropsEveryCreeperRewardInLegalStacks() {
        Board.getInstance().setFactionAt(faction, new FLocation(player));
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.tnt-vault", false);
        AtlasConfig.getInstance().reload();
        Creeper creeper = player.getWorld().spawn(player.getLocation(), Creeper.class);
        int limit = Material.TNT.getMaxStackSize();
        int amount = 2 * limit + 1;
        new BukkitSpawnerEventHandler().onStackedEntityDeath(creeper, null, amount, 0);
        assertEquals(0, faction.getTNT());
        List<Integer> drops = player.getWorld().getEntities().stream()
                .filter(Item.class::isInstance)
                .map(entity -> ((Item) entity).getItemStack())
                .filter(stack -> stack.getType() == Material.TNT)
                .map(ItemStack::getAmount).sorted().toList();
        assertEquals(List.of(1, limit, limit), drops);
    }

    @Test
    void largeCreeperDropsSpreadWorkAcrossTicksWithoutLosingTheRemainder() {
        Creeper creeper = player.getWorld().spawn(player.getLocation(), Creeper.class);
        int amount = 65 * Material.TNT.getMaxStackSize() + 1;
        new BukkitSpawnerEventHandler().onStackedEntityDeath(creeper, null, amount, 0);
        int firstTick = droppedTnt();
        assertTrue(firstTick > 0 && firstTick < amount);
        server.getScheduler().performTicks(4);
        assertEquals(amount, droppedTnt());
    }

    private int droppedTnt() {
        return player.getWorld().getEntities().stream()
                .filter(Item.class::isInstance)
                .map(entity -> ((Item) entity).getItemStack())
                .filter(stack -> stack.getType() == Material.TNT)
                .mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    void cancelledAndDeniedActionsDoNotCount() {
        Block block = player.getWorld().getBlockAt(1, 65, 1);
        block.setType(Material.STONE);
        Mission breaking = start(MissionType.BLOCK_BREAK);
        BlockBreakEvent breakingEvent = new BlockBreakEvent(block, player);
        breakingEvent.setCancelled(true);
        listener.onBlockBreak(breakingEvent);
        assertEquals(0, breaking.getCurrentStatus());
        breakingEvent.setCancelled(false);
        listener.onBlockBreak(breakingEvent);
        assertEquals(1, breaking.getCurrentStatus());

        Mission placing = start(MissionType.BLOCK_PLACE);
        BlockPlaceEvent placement = new BlockPlaceEvent(block, block.getState(), block,
                new ItemStack(Material.STONE), player, true, EquipmentSlot.HAND);
        placement.setCancelled(true);
        listener.onBlockPlacement(placement);
        placement.setCancelled(false);
        placement.setBuild(false);
        listener.onBlockPlacement(placement);
        assertEquals(0, placing.getCurrentStatus());
        placement.setBuild(true);
        listener.onBlockPlacement(placement);
        assertEquals(1, placing.getCurrentStatus());

        Mission pearl = start(MissionType.PEARL_USE);
        PlayerTeleportEvent teleport = new PlayerTeleportEvent(player, player.getLocation(), player.getLocation(),
                PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
        teleport.setCancelled(true);
        listener.onTeleport(teleport);
        assertEquals(0, pearl.getCurrentStatus());
        teleport.setCancelled(false);
        listener.onTeleport(teleport);
        assertEquals(1, pearl.getCurrentStatus());
    }

    @Test
    void cancelledFishingAndDamageAndNonPositiveExperienceCannotAdvanceMissions() {
        PlayerMock target = server.addPlayer("Target");
        Mission fishing = start(MissionType.FISH);
        PlayerFishEvent fish = new PlayerFishEvent(player, target, new FishHookMock(server, UUID.randomUUID()),
                PlayerFishEvent.State.CAUGHT_ENTITY);
        fish.setCancelled(true);
        listener.onFishEvent(fish);
        assertEquals(0, fishing.getCurrentStatus());
        fish.setCancelled(false);
        listener.onFishEvent(fish);
        assertEquals(1, fishing.getCurrentStatus());

        Mission damage = start(MissionType.DAMAGE_DEALT);
        EntityDamageByEntityEvent hit = new EntityDamageByEntityEvent(player, target,
                EntityDamageEvent.DamageCause.ENTITY_ATTACK, 3D);
        hit.setCancelled(true);
        listener.onDamageDealt(hit);
        assertEquals(0, damage.getCurrentStatus());
        hit.setCancelled(false);
        listener.onDamageDealt(hit);
        assertEquals(3, damage.getCurrentStatus());

        Mission xp = start(MissionType.EXP_GAINED);
        listener.onExpGain(new PlayerExpChangeEvent(player, -1));
        listener.onExpGain(new PlayerExpChangeEvent(player, 0));
        BukkitSpawnerEventHandler spawners = new BukkitSpawnerEventHandler();
        spawners.onStackedEntityDeath(player, player, 1, 0);
        spawners.onStackedEntityDeath(player, player, 1, -1);
        assertEquals(0, xp.getCurrentStatus());
    }

    @Test
    void stackedAndNormalEventsCompleteOnceEvenWhenTheRewardTriggersAnotherEvent() {
        Mission mission = start(MissionType.EXP_GAINED);
        AtomicInteger deliveries = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            deliveries.incrementAndGet();
            assertNull(faction.getMissionStatus());
            listener.onExpGain(new PlayerExpChangeEvent(player, 10));
            return true;
        });

        listener.onExpGain(new PlayerExpChangeEvent(player, 1));
        new BukkitSpawnerEventHandler().onStackedEntityDeath(player, player, 1, 10);
        listener.onExpGain(new PlayerExpChangeEvent(player, 10));
        assertEquals(10, mission.getCurrentStatus());
        assertEquals(10, MemberActivity.snapshot(FPlayers.getInstance().getByPlayer(player),
                ActivityPeriod.SEASON, GameTime.millis()).get("missions").intValueExact());
        assertEquals(1, deliveries.get());
        assertNull(faction.getMissionType());
    }

    @Test
    void placeholderInvalidCostAndUnavailableCommandsNeverDebit() {
        assertFalse(new FactionShop(player).execute(16, null));
        configure("your command here!<player> is the placeholder for the player");
        assertFalse(new FactionShop(player).execute(16, null));
        configure("factions reward", "missingreward <player>");
        AtomicInteger deliveries = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            deliveries.incrementAndGet();
            return true;
        });
        assertTrue(new FactionShop(player).execute(16, null));
        assertEquals(0, deliveries.get());
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", -5);
        AtlasConfig.getInstance().reload();
        assertFalse(new FactionShop(player).execute(16, null));
        assertEquals(20, faction.getPoints());
    }

    @Test
    void gatedShopChecksTheCurrentLevelBeforeSpendingAndSkipsMalformedRequirements() {
        String path = "shop-settings.items.3.minimum-level";
        ConfigurationTestFiles.set(plugin, "menus.yml", path, "one");
        configure("factions reward");
        assertFalse(new FactionShop(player).execute(16, null));
        ConfigurationTestFiles.set(plugin, "menus.yml", path, 1);
        configure("factions reward");
        AtomicInteger deliveries = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            deliveries.incrementAndGet();
            return true;
        });
        assertTrue(new FactionShop(player).execute(16, null));
        assertEquals(20, faction.getPoints());
        assertEquals(0, deliveries.get());
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.levels",
                List.of(Map.of("name", "Fishers", "xp", 2, "points", 0)));
        AtlasConfig.getInstance().reload();
        FactionShop shop = new FactionShop(player);
        assertTrue(shop.execute(16, null));
        PlayerFishEvent catchFish = new PlayerFishEvent(player, player, new FishHookMock(server, UUID.randomUUID()),
                PlayerFishEvent.State.CAUGHT_FISH);
        catchFish.setCancelled(true);
        listener.onFishEvent(catchFish);
        listener.onFishEvent(new PlayerFishEvent(player, player, new FishHookMock(server, UUID.randomUUID()),
                PlayerFishEvent.State.CAUGHT_ENTITY));
        assertTrue(((MemoryFaction) faction).getProgress().isEmpty());
        assertEquals(20, faction.getPoints());
        assertEquals(0, deliveries.get());
        catchFish.setCancelled(false);
        listener.onFishEvent(catchFish);
        assertTrue(shop.execute(16, null));
        assertEquals(18, faction.getPoints());
        assertEquals(1, deliveries.get());
    }

    @Test
    void currentOfferDisplaysAndDebitsExactCostAndOldMenuCannotSpend() {
        configure("factions reward <player>");
        FactionShop old = new FactionShop(player);
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", 13);
        AtlasConfig.getInstance().reload();
        old.execute(16, null);
        assertEquals(20, faction.getPoints());
        AtomicInteger deliveries = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            assertEquals("River", args[1]);
            deliveries.incrementAndGet();
            return true;
        });
        FactionShop shop = new FactionShop(player);
        assertTrue(shop.getInventory().getItem(16).getItemMeta().getLore().toString().contains("13 Points"));
        shop.execute(16, null);
        shop.execute(16, null);
        assertEquals(7, faction.getPoints());
        assertEquals(1, deliveries.get());
    }

    @Test
    void oldPriceLineUsesTheCurrentDebitWithoutChangingCustomLore() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.lore",
                Arrays.asList("Keep this line", "&6&l* &ePrice: &f500 Points"));
        configure("factions reward");
        FactionShop shop = new FactionShop(player);
        String lore = shop.getInventory().getItem(16).getItemMeta().getLore().toString();
        assertTrue(lore.contains("Keep this line"));
        assertTrue(lore.contains("2 Points"));
        assertFalse(lore.contains("500 Points"));
    }

    @Test
    void missingPriceOrCommandsCannotBeFilledFromAnotherOffer() {
        configure("factions reward");
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", null);
        AtlasConfig.getInstance().reload();
        assertFalse(new FactionShop(player).execute(16, null));
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.1.commands", null);
        AtlasConfig.getInstance().reload();
        assertFalse(new FactionShop(player).execute(10, null));
        assertEquals(20, faction.getPoints());
    }

    @Test
    void invalidCostsAndMixedCommandListsDisableAnOffer() {
        configure("factions reward");
        for (Object cost : Arrays.asList("free", 1.25, 2147483648L)) {
            ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", cost);
            AtlasConfig.getInstance().reload();
            assertFalse(new FactionShop(player).execute(16, null));
        }
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", 2);
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.commands",
                Arrays.asList("factions reward", Collections.singletonMap("invalid", 1)));
        AtlasConfig.getInstance().reload();
        assertFalse(new FactionShop(player).execute(16, null));
        assertEquals(20, faction.getPoints());
    }

    @Test
    void commandMapRejectionBeforeExecutionRefundsButAnExceptionRequiresReview() {
        configure("factions reward", "factions unexpected");
        AtomicInteger attempts = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("provider failed after dispatch");
        });
        FactionShop shop = new FactionShop(player);
        rejectNextDispatch = true;
        shop.execute(16, null);
        assertEquals(0, attempts.get());
        assertEquals(20, faction.getPoints());
        shop.execute(16, null);
        assertEquals(1, attempts.get());
        assertEquals(18, faction.getPoints());
    }

    @Test
    void laterDispatchRejectionKeepsDebitAndStopsBeforeThirdCommand() {
        configure("factions first", "factions missing", "factions third");
        AtomicInteger attempts = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            attempts.incrementAndGet();
            rejectNextDispatch = true;
            return true;
        });
        new FactionShop(player).execute(16, null);
        assertFalse(rejectNextDispatch);
        assertEquals(1, attempts.get());
        assertEquals(18, faction.getPoints());
    }

    @Test
    void achievementCommandsContinueAfterUsageButStopAtAnUnknownCommand() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.entries", List.of(
                Map.of("id", "catch", "name", "Catch", "tier", "Gold", "source", "fish", "target", 1,
                        "xp", 0, "points", 3, "commands", List.of("factions usage", "factions second",
                                "missingreward", "factions unexpected"))));
        AtlasConfig.getInstance().reload();
        List<String> attempts = new ArrayList<>();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            attempts.add(args[0]);
            return !"usage".equals(args[0]);
        });

        Progression.record(faction, FPlayers.getInstance().getByPlayer(player), ProgressSource.FISH, 1);
        server.getScheduler().performTicks(2);
        assertEquals(List.of("usage", "second"), attempts);
        assertEquals(23, faction.getPoints());
    }

    @Test
    void registeredCommandReturningFalseIsStillDispatchedByBukkit() {
        configure("factions reward", "factions second");
        AtomicInteger attempts = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) ->
                attempts.incrementAndGet() != 1);
        new FactionShop(player).execute(16, null);
        assertEquals(2, attempts.get());
        assertEquals(18, faction.getPoints());
    }

    @Test
    void leavingTheFactionInvalidatesAnOpenShop() {
        configure("factions reward");
        FactionShop shop = new FactionShop(player);
        FPlayers.getInstance().getByPlayer(player).setFaction(Factions.getInstance().createFaction(), false);
        shop.execute(16, null);
        assertEquals(20, faction.getPoints());
    }

    @Test
    void partialDeliveryStopsWithoutPayingOrRefundingTwice() {
        configure("factions reward", "factions fail", "factions unexpected");
        AtomicInteger attempts = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            if (attempts.incrementAndGet() == 2) throw new IllegalStateException("uncertain delivery");
            return true;
        });
        new FactionShop(player).execute(16, null);
        assertEquals(2, attempts.get());
        assertEquals(18, faction.getPoints());
    }

    private Mission start(MissionType type) {
        Mission mission = new Mission(type, 10, new ItemStack(Material.STONE),
                Collections.singletonList("factions reward"), "test");
        faction.setMissionType(type);
        faction.setMissionStatus(mission);
        return mission;
    }

    private void configure(String... commands) {
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.commands", Arrays.asList(commands));
        AtlasConfig.getInstance().reload();
    }
}
