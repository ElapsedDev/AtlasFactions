package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.tnt.CmdTntDeposit;
import com.massivecraft.factions.commands.tnt.CmdTntWithdraw;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.EXPUtility;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceCommandsTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock staff;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Leader", Permission.CREATE, Permission.BANK, Permission.TNTFILL, Permission.VAULT);
        staff = player("Staff", Permission.MANAGE_POINTS, Permission.EXP_ADMIN, Permission.BANK_ADMIN,
                Permission.TNT_ADMIN);
        faction = create(leader, "River");
    }

    private int total(String metric) {
        return MemberActivity.snapshot(member(leader), ActivityPeriod.SEASON, GameTime.millis())
                .get(metric).intValueExact();
    }

    @Test
    void staffAdjustmentsAffectOnlyTheRequestedBalance() {
        dispatch(staff, "money add River 80");
        dispatch(staff, "exp add River 30");
        dispatch(staff, "tnt add River 35");
        dispatch(staff, "points give River 18");
        assertEquals(80, faction.getBalance());
        assertEquals(30, faction.getExp());
        assertEquals(35, faction.getTNT());
        assertEquals(18, faction.getPoints());

        dispatch(staff, "bank remove River 15");
        dispatch(staff, "exp remove River 10");
        dispatch(staff, "tnt remove River 7");
        dispatch(staff, "points take River 4");
        assertEquals(65, faction.getBalance());
        assertEquals(20, faction.getExp());
        assertEquals(28, faction.getTNT());
        assertEquals(14, faction.getPoints());
        dispatch(leader, "points clear River");
        assertEquals(14, faction.getPoints());
    }

    @Test
    void pointCommandsReportOnlyTheAppliedChangeAtBothIntegerLimits() {
        plugin.initializeMessages();
        faction.addPoints(Integer.MAX_VALUE - 2);
        messages(staff);
        dispatch(staff, "points give River 10");
        assertEquals(Integer.MAX_VALUE, faction.getPoints());
        assertTrue(messages(staff).contains("given 2 points"));
        dispatch(staff, "points clear River");
        faction.addPoints(Integer.MIN_VALUE + 3);
        dispatch(staff, "points take River 10");
        assertEquals(Integer.MIN_VALUE, faction.getPoints());
        String feedback = messages(staff);
        assertTrue(feedback.contains("taken 3 points"), feedback);
    }

    @Test
    void customPointDeductionFeedbackSurvivesMigrationAndReload() {
        String original = TL.COMMAND_CREDITS_TAKE.getDefault();
        try {
            ConfigurationTestFiles.set(plugin, "messages.yml", "COMMAND.CREDITS.TAKE", "Deducted <point>");
            plugin.initializeMessages();
            plugin.initializeMessages();
            faction.addPoints(8);
            dispatch(staff, "points take River 2");
            assertTrue(messages(staff).contains("Deducted 2"));
            assertEquals(6, faction.getPoints());
        } finally {
            TL.COMMAND_CREDITS_TAKE.setDefault(original);
        }
    }

    @Test
    void transfersWithNoEconomyProviderLeaveTheBalanceAndHistoryIntact() {
        faction.depositMoney(200);
        dispatch(leader, "money deposit 20");
        assertEquals(200, faction.getBalance());
        dispatch(leader, "money withdraw all");
        assertEquals(200, faction.getBalance());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.BANK).isEmpty());
        assertEquals(0, total("money-in"));
        assertEquals(0, total("money-out"));
    }

    @Test
    void experienceDepositsAndWithdrawalsConserveBothBalances() {
        EXPUtility.addEXP(50, leader);
        dispatch(leader, "exp deposit 51");
        assertEquals(0, faction.getExp());
        dispatch(leader, "exp deposit 20");
        assertEquals(20, faction.getExp(), () -> messages(leader));
        assertEquals(30, leader.getTotalExperience());
        dispatch(leader, "exp withdraw 21");
        assertEquals(20, faction.getExp());
        dispatch(leader, "exp withdraw 12");
        assertEquals(8, faction.getExp());
        assertEquals(42, leader.getTotalExperience());
        assertEquals(20, total("exp-in"));
        assertEquals(12, total("exp-out"));
        assertEquals(2, Records.getInstance().getRecords(faction, FactionAction.BANK).size());
    }

    @Test
    void tntTransfersRespectInventorySpaceAndNeverSpendUndeliveredItems() {
        leader.getInventory().setItem(0, new ItemStack(Material.TNT, 5));
        leader.getInventory().setItem(9, new ItemStack(Material.TNT, 15));
        dispatch(leader, "tnt deposit 21");
        assertEquals(0, faction.getTNT());
        dispatch(leader, "tnt deposit 12");
        assertEquals(12, faction.getTNT(), () -> messages(leader));
        assertNull(leader.getInventory().getItem(0));
        assertEquals(8, leader.getInventory().getItem(9).getAmount());

        // MockBukkit also considers auxiliary player slots when inserting items.
        for (int slot = 0; slot < leader.getInventory().getSize(); slot++) {
            leader.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }
        leader.getInventory().setItem(1, new ItemStack(Material.TNT, 61));
        dispatch(leader, "tnt withdraw 10");
        assertEquals(64, leader.getInventory().getItem(1).getAmount());
        assertEquals(9, faction.getTNT());
        dispatch(leader, "tnt withdraw 9");
        assertEquals(9, faction.getTNT());
        assertEquals(12, total("tnt-in"));
        assertEquals(3, total("tnt-out"));
        assertEquals(2, Records.getInstance().getRecords(faction, FactionAction.BANK).size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void competingTransferCannotSpendTheSameBalanceOrStorageSpace(boolean deposit) throws InterruptedException {
        int capacity = faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion();
        faction.depositTNT(deposit ? capacity - 1 : 1);
        if (deposit) leader.getInventory().setItem(0, new ItemStack(Material.TNT));

        // A dispenser on another region thread competes for the last item or storage slot.
        Thread competing = new Thread(() -> {
            synchronized (faction) {
                if (deposit && faction.getTNT() < capacity) faction.depositTNT(1);
                if (!deposit && faction.getTNT() > 0) faction.withdrawTNT(1);
            }
        });
        CommandContext context = new CommandContext(leader, Collections.singletonList("1"), "tnt");
        context.player = new PlayerMock(server, "Transfer") {
            @Override
            public PlayerInventory getInventory() {
                if (competing.getState() == Thread.State.NEW) {
                    competing.start();
                    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
                    while (competing.isAlive() && competing.getState() != Thread.State.BLOCKED) {
                        assertTrue(System.nanoTime() < deadline, "Competing transfer stalled");
                        Thread.yield();
                    }
                }
                return leader.getInventory();
            }
        };
        if (deposit) new CmdTntDeposit().perform(context);
        else new CmdTntWithdraw().perform(context);
        competing.join(2000);
        assertEquals(Thread.State.TERMINATED, competing.getState());
        assertEquals(deposit ? capacity : 0, faction.getTNT());
        assertEquals(!deposit, leader.getInventory().contains(Material.TNT));
    }

    @Test
    void staffRemovalCannotOverdrawADepletedVault() {
        faction.depositTNT(1);
        dispatch(leader, "tnt withdraw 1");
        dispatch(staff, "tnt remove River 1");
        assertEquals(0, faction.getTNT());
    }

    @Test
    void fillingOutsideControlledLandLeavesTheVaultUntouched() {
        faction.depositTNT(64);
        dispatch(leader, "tnt fill 10 5");
        assertEquals(64, faction.getTNT());
    }

    @Test
    void invalidVaultAmountsNeverChangeTheLedger() {
        for (String asset : new String[] {"exp", "tnt", "money"}) {
            for (String amount : new String[] {"0", "-1", "invalid", "2147483648"}) {
                dispatch(staff, asset + " add River " + amount);
                dispatch(leader, asset + " withdraw " + amount);
                assertEquals(0, faction.getExp());
                assertEquals(0, faction.getBalance());
                assertEquals(0, faction.getTNT());
            }
        }
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.BANK).isEmpty());
    }
}
