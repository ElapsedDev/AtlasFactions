package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.misc.CmdMission;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.util.ItemBuilder;
import com.massivecraft.factions.util.MaterialResolver;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MissionMenu extends Menu {

    private final Player player;
    private final Faction faction;

    private ItemStack[] contents = new ItemStack[0];
    private List<MenuEntry.Mission> missions = Collections.emptyList();
    private int rows;
    private int itemIndex = 0;
    private boolean init = false;
    private boolean spinning;

    public MissionMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getMissionTitle(),
                AtlasConfig.getInstance().getMenu().getMissionRows(),
                MenuType.MISSION
        );

        this.player = player;
        this.faction = FPlayers.getInstance().getByPlayer(player).getFaction();
        rows = AtlasConfig.getInstance().getMenu().getMissionRows();
        reloadMissions(AtlasConfig.getInstance().getMenu());

        init();
    }

    public void shuffle() {
        if (contents.length == 0) return;

        int startingIndex = ThreadLocalRandom.current().nextInt(this.contents.length);
        for (int index = 0; index < startingIndex; index++) {
            for (int itemstacks = 0; itemstacks < rows * 9; itemstacks++) {
                setItem(itemstacks, contents[(itemstacks + itemIndex) % contents.length]);
            }
            itemIndex++;
        }
    }

    private boolean canChangeMission(MenuSettings settings) {
        if (!player.isOnline() || AtlasConfig.getInstance().getMenu() != settings) return false;
        CommandContext context = new CommandContext(player, Collections.emptyList(), "mission");
        CmdMission command = FactionsPlugin.getInstance().getBaseCommand().cmdMission;
        return context.faction == faction && command.isEnabled(context)
                && command.requirements.computeRequirements(context, false);
    }

    public void init() {

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        if (!spinning) reloadMissions(settings);

        if (settings.getMissionStyle().equalsIgnoreCase("RANDOM")) {

            ItemStack itemStack;

            if (faction.getMissionType() != null && faction.getMissionStatus() != null) {

                Mission mission = faction.getMissionStatus();
                MenuEntry.Mission entry = getMissionEntry(mission.getId());

                itemStack = entry == null
                        ? ItemLibrary.getInstance().create(ItemIcons.MISSION_RANDOM)
                        : createMissionItem(entry, mission, true);

                setItem(settings.getMissionDisableSlot(), ItemLibrary.getInstance().create(ItemIcons.MISSION_DISABLE), event -> {
                    if (!canChangeMission(settings)) return;
                    faction.setMissionStatus(null);
                    faction.setMissionType(null);
                    TL.COMMAND_MISSION_DISABLED.send(player);
                    new MissionMenu(player).displayMenu();
                });

            } else {
                itemStack = new ItemBuilder(ItemLibrary.getInstance().create(ItemIcons.MISSION_RANDOM))
                        .setGlowing(false)
                        .build();
            }

            setItem(settings.getMissionRandomSlot(), itemStack, event -> {

                if (!canChangeMission(settings) || faction.getMissionType() != null) return;

                if (spinning) return;
                if (contents.length == 0) return;

                this.spinning = true;

                shuffle();

                int counter = 0;
                for (int i = 0; i < 60; i++) {

                    counter += i > 50 ? (i > 55 ? 5 : 3) : 1;

                    FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                            "mission-menu-spin",
                            player,
                            counter,
                            () -> {
                                itemIndex++;

                                for (int itemstacks = 0; itemstacks < rows * 9; itemstacks++) {
                                    setItem(itemstacks, contents[(itemstacks + itemIndex) % contents.length]);
                                }

                            });
                }

                FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                        "mission-selection",
                        player,
                        counter + 20L,
                        () -> {

                            if (!canChangeMission(settings) || faction.getMissionType() != null) return;
                            fillEmptyBypass(XMaterial.GRAY_STAINED_GLASS_PANE.parseItem());

                            int key = MathUtility.randomInteger(0, contents.length - 1);

                            setItem(settings.getMissionRandomSlot(), contents[key]);

                            MenuEntry.Mission selected = missions.get(key);
                            MissionType missionType = selected.getType();
                            List<String> commands = selected.getRewards();

                            int max = selected.getMaximum();
                            int min = selected.getMinimum();
                            int requiredAmount = MathUtility.randomInteger(min, max);

                            Mission mission;

                            if (missionType == MissionType.BLOCK_BREAK || missionType  == MissionType.BLOCK_PLACE || missionType == MissionType.ENTITY_KILL) {
                                mission = getMission(missionType, selected.getId(), requiredAmount, commands, selected.getTarget().split(":"));
                            } else {
                                mission = getMission(missionType, selected.getId(), requiredAmount, commands);
                            }

                            faction.setMissionType(missionType);
                            faction.setMissionStatus(mission);
                        });

                FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                        "mission-menu-complete",
                        player,
                        counter + 40L,
                        () -> {
                            spinning = false;
                            init();
                            menuUpdate(this::init);
                        });
            });

        } else {

            if (!init) {
                menuUpdate(this::init);
            }

            for (MenuEntry.Mission entry : missions) {
                MissionType missionType = entry.getType();
                List<String> commands = entry.getRewards();
                int max = entry.getMaximum();
                int min = entry.getMinimum();
                int requiredAmount = MathUtility.randomInteger(min, max);

                ItemStack itemStack;

                if (faction.getMissionType() != null && faction.getMissionType() == missionType && faction.getMissionStatus() != null && faction.getMissionStatus().getId().equalsIgnoreCase(entry.getId())) {
                    Mission mission = faction.getMissionStatus();
                    itemStack = createMissionItem(entry, mission, true);
                } else {
                    itemStack = new ItemBuilder(ItemLibrary.getInstance().create(entry.getShowcaseItem()))
                            .setGlowing(false)
                            .build();
                }

                setItem(entry.getSlot(), itemStack, event -> {

                    if (!canChangeMission(settings) || faction.getMissionType() != null) return;

                    Mission mission = getMission(missionType, entry.getId(), requiredAmount, commands, entry.getTarget().split(":"));

                    faction.setMissionType(missionType);
                    faction.setMissionStatus(mission);
                });
            }

            setItem(settings.getMissionDisableSlot(), ItemLibrary.getInstance().create(ItemIcons.MISSION_DISABLE), event -> {
                if (!canChangeMission(settings)) return;
                faction.setMissionStatus(null);
                faction.setMissionType(null);
                TL.COMMAND_MISSION_DISABLED.send(player);
                new MissionMenu(player).displayMenu();
            });
        }
    }

    private void reloadMissions(MenuSettings settings) {
        this.rows = settings.getMissionRows();
        this.missions = settings.getMissions();
        this.contents = new ItemStack[missions.size()];

        for (int index = 0; index < missions.size(); index++) {
            contents[index] = ItemLibrary.getInstance().create(missions.get(index).getShowcaseItem());
        }
    }

    private MenuEntry.Mission getMissionEntry(String id) {
        for (MenuEntry.Mission mission : missions) {
            if (mission.getId().equalsIgnoreCase(id)) return mission;
        }
        return null;
    }

    private ItemStack createMissionItem(MenuEntry.Mission entry, Mission mission, boolean glowing) {
        String target = "N/A";
        if (mission.getType().isTypeNeeded()) {
            target = mission.getItemStack() != null
                    ? mission.getItemStack().getType().name()
                    : mission.getEntityType().getName();
        }

        return new ItemBuilder(ItemLibrary.getInstance().create(
                entry.getActiveItem(),
                new Refactor("<required>", mission.getRequiredAmount()),
                new Refactor("<status>", mission.getCurrentStatus()),
                new Refactor("<action>", mission.getType().getDisplayName()),
                new Refactor("<type>", target)
        ))
                .setGlowing(glowing)
                .build();
    }

    public Mission getMission(MissionType type, String key, int requiredAmount, List<String> commands, String... data) {
        Mission mission;

        switch (type) {
            case BLOCK_PLACE:
            case BLOCK_BREAK:
                String material = data.length == 0 ? "RANDOM" : String.join(":", data);
                mission = new Mission(
                        type,
                        requiredAmount,
                        material.equalsIgnoreCase("RANDOM")
                                ? getRandomMaterial()
                                : MaterialResolver.createItem(material, 1),
                        commands,
                        key
                );
                TL.COMMAND_MISSION_START_EXTRA.send(faction,
                        new Refactor("<mission>", type.getDisplayName()),
                        new Refactor("<type>", mission.getItemStack().getType().name()),
                        new Refactor("<amount>", mission.getRequiredAmount()));
                break;
            case ENTITY_KILL:
                mission = new Mission(type, requiredAmount, data[0].equalsIgnoreCase("RANDOM") ? getRandomEntity() : EntityType.valueOf(data[0]), commands, key);
                TL.COMMAND_MISSION_START_EXTRA.send(faction,
                        new Refactor("<mission>", type.getDisplayName()),
                        new Refactor("<type>", mission.getEntityType().getName()),
                        new Refactor("<amount>", mission.getRequiredAmount()));
                break;
            default:
                mission = new Mission(type, requiredAmount, commands, key);
                TL.COMMAND_MISSION_START_NORMAL.send(faction,
                        new Refactor("<mission>", type.getDisplayName()),
                        new Refactor("<amount>", mission.getRequiredAmount()));
        }

        return mission;
    }

    public ItemStack getRandomMaterial() {

        List<Material> materials = new ArrayList<>();

        for (Material material : Material.values()) {

            if (material == Material.BEDROCK || material == Material.BARRIER) continue;

            if (material.isBlock() && material.isSolid()) materials.add(material);
        }

        int random = MathUtility.randomInteger(0, materials.size() - 1);

        return new ItemStack(materials.get(random), 1);
    }

    public EntityType getRandomEntity() {

        List<EntityType> entityTypes = new ArrayList<>();

        for (EntityType entityType : AtlasConfig.getInstance().getFaction().getValidEntityTypes()) {
            entityTypes.add(entityType);
        }

        int random = MathUtility.randomInteger(0, entityTypes.size() - 1);
        return entityTypes.get(random);
    }
}
