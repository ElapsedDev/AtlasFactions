package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MenuAdapter {

    private MenuAdapter() {}

    public static final class DashboardItems implements ConfigAdapter {

        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field,
                           String path, Object defaultValue) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyList();
            List<MenuEntry.Item> items = new ArrayList<>();
            for (String id : section.getKeys(false)) {
                String item = path + '.' + id;
                if (config.getBoolean(item + ".enabled", true) && config.isInt(item + ".slot")) {
                    items.add(new MenuEntry.Item(id, item, config.getInt(item + ".slot")));
                }
            }
            return Collections.unmodifiableList(items);
        }
    }

    public static final class Labels implements ConfigAdapter {

        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field,
                           String path, Object defaultValue) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();
            Map<String, String> labels = new LinkedHashMap<>();
            for (String key : section.getKeys(false)) {
                if (section.isString(key)) labels.put(key, section.getString(key));
            }
            return Collections.unmodifiableMap(labels);
        }
    }

    public static final class IntegerList implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            return Collections.unmodifiableList(new ArrayList<>(config.getIntegerList(path)));
        }
    }

    public static final class AuditSlots implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            Map<FactionAction, Integer> slots = new LinkedHashMap<>();
            for (FactionAction action : FactionAction.values()) {
                String panelPath = path + '.' + action.name() + ".panel";
                if (config.isConfigurationSection(panelPath)) {
                    slots.put(action, config.getInt(panelPath + ".slot", -1));
                }
            }
            return Collections.unmodifiableMap(slots);
        }
    }

    public static final class PermissionItems implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();

            Map<PermissableAction, Integer> slots = new LinkedHashMap<>();
            for (String key : section.getKeys(false)) {
                PermissableAction action = PermissableAction.fromString(key);

                if (action == null) {
                    plugin.getLogger().warning("Ignoring invalid permission menu entry at " + path + '.' + key);
                    continue;
                }

                slots.put(action, section.getInt(key + ".slot", -1));
            }
            return Collections.unmodifiableMap(slots);
        }
    }

    public static final class PlayerSettings implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyList();

            List<MenuEntry.Item> items = new ArrayList<>();
            for (String key : section.getKeys(false)) {
                String itemPath = path + '.' + key;

                try {
                    String setting = key.toUpperCase(Locale.ROOT);
                    SettingsMenu.FactionSettings.valueOf(setting);
                    if (!config.isConfigurationSection(itemPath)) continue;
                    items.add(new MenuEntry.Item(setting, itemPath, config.getInt(itemPath + ".slot", -1)));
                } catch (IllegalArgumentException exception) {
                    warn(plugin, itemPath, exception);
                }
            }
            return Collections.unmodifiableList(items);
        }
    }

    public static final class ShopItems implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyList();

            List<MenuEntry.Shop> items = new ArrayList<>();
            for (String key : section.getKeys(false)) {
                String itemPath = path + '.' + key;
                if (!config.isConfigurationSection(itemPath)) continue;

                List<?> rawCommands = config.getList(itemPath + ".commands", null);
                int cost = config.getInt(itemPath + ".cost", -1);
                String requirement = itemPath + ".minimum-level";
                int minimumLevel = config.getInt(requirement, 0);
                int slot = config.getInt(itemPath + ".slot", -1);
                if (!config.isInt(itemPath + ".cost") || cost < 0 || !config.isInt(itemPath + ".slot") || slot < 0
                        || (config.contains(requirement) && !config.isInt(requirement))
                        || minimumLevel < 0 || minimumLevel > 100
                        || rawCommands == null || rawCommands.stream().anyMatch(ShopItems::invalidCommand)) {
                    plugin.getLogger().warning("Skipping invalid or unconfigured shop offer " + itemPath);
                    continue;
                }
                // An explicit empty list disables a template until the owner supplies delivery commands.
                if (rawCommands.isEmpty()) continue;
                items.add(new MenuEntry.Shop(
                        key, itemPath, slot, cost, immutableStrings(config.getStringList(itemPath + ".commands")), minimumLevel
                ));
            }
            return Collections.unmodifiableList(items);
        }

        private static boolean invalidCommand(Object raw) {
            if (!(raw instanceof String)) return true;
            String command = (String) raw;
            String trimmed = command.trim();
            return trimmed.isEmpty() || trimmed.toLowerCase(Locale.ROOT).startsWith("your command here")
                    || command.indexOf('\n') >= 0 || command.indexOf('\r') >= 0;
        }
    }

    public static final class CornerPanels implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyList();

            List<MenuEntry.CornerPanel> panels = new ArrayList<>();
            for (String key : section.getKeys(false)) {
                String panelPath = path + '.' + key;
                if (!config.isConfigurationSection(panelPath)) continue;

                List<MenuEntry.Corner> corners = new ArrayList<>();
                ConfigurationSection cornerSection = config.getConfigurationSection(panelPath + ".corners");

                if (cornerSection != null) {
                    for (String cornerKey : cornerSection.getKeys(false)) {
                        String cornerPath = panelPath + ".corners." + cornerKey;
                        corners.add(new MenuEntry.Corner(
                                cornerKey,
                                cornerPath,
                                config.getInt(cornerPath + ".slot", -1),
                                config.getString(cornerPath + ".location", ""),
                                immutableStrings(config.getStringList(cornerPath + ".reg-lore")),
                                immutableStrings(config.getStringList(cornerPath + ".staff-lore"))
                        ));
                    }
                }

                panels.add(new MenuEntry.CornerPanel(
                        key,
                        panelPath,
                        config.getInt(panelPath + ".slot", -1),
                        config.getInt(panelPath + ".rows", 1),
                        Collections.unmodifiableList(corners)
                ));
            }
            return Collections.unmodifiableList(panels);
        }
    }

    public static final class Missions implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyList();

            List<MenuEntry.Mission> missions = new ArrayList<>();
            for (String key : section.getKeys(false)) {
                String missionPath = path + '.' + key;

                try {
                    MissionType type = MissionType.matchMission(config.getString(missionPath + ".settings.type"));
                    if (type == null) throw new IllegalArgumentException("Unknown mission type");
                    int minimum = config.getInt(missionPath + ".settings.min", 1);
                    int maximum = config.getInt(missionPath + ".settings.max", 1);
                    if (minimum > maximum) {
                        throw new IllegalArgumentException("Mission minimum cannot exceed its maximum");
                    }

                    String target = config.getString(missionPath + ".settings.target", "RANDOM");
                    if (target == null || target.trim().isEmpty()) target = "RANDOM";

                    missions.add(new MenuEntry.Mission(
                            key,
                            ItemKey.of(missionPath + ".item.showcase"),
                            ItemKey.of(missionPath + ".item.active"),
                            config.getInt(missionPath + ".item.slot", -1),
                            type,
                            immutableStrings(config.getStringList(missionPath + ".settings.rewards")),
                            minimum,
                            maximum,
                            target
                    ));
                } catch (RuntimeException exception) {
                    warn(plugin, missionPath, exception);
                }
            }
            return Collections.unmodifiableList(missions);
        }
    }

    public static final class UpgradeItems implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            List<MenuEntry.Upgrade> items = new ArrayList<>();
            loadUpgrades(plugin, config, path + ".multipliers", items);
            loadUpgrades(plugin, config, path + ".expansions", items);
            return Collections.unmodifiableList(items);
        }

        private void loadUpgrades(
                FactionsPlugin plugin,
                FileConfiguration config,
                String path,
                List<MenuEntry.Upgrade> items
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return;

            for (String key : section.getKeys(false)) {
                String itemPath = path + '.' + key;

                try {
                    UpgradeType type = UpgradeType.valueOf(key.toUpperCase(Locale.ROOT));
                    items.add(new MenuEntry.Upgrade(type, itemPath, config.getInt(itemPath + ".slot", -1)));
                } catch (IllegalArgumentException exception) {
                    warn(plugin, itemPath, exception);
                }
            }
        }
    }

    private static List<String> immutableStrings(List<String> values) {
        return Collections.unmodifiableList(new ArrayList<>(values));
    }

    private static void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
