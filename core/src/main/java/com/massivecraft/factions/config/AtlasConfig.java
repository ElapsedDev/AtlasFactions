package com.massivecraft.factions.config;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.FlySettings;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.config.settings.PluginSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.config.settings.UpgradeSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.item.ItemLibrary;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.logging.Level;

public final class AtlasConfig {

    private static final String MAIN_CONFIG = "config.yml";
    private static final String FACTIONS_CONFIG = "factions.yml";
    private static final String MENUS_CONFIG = "menus.yml";

    private static final String[] FACTION_SECTIONS = {
            "faction-settings",
            "member-stats",
            "commands",
            "anti-sethome",
            "chest-settings",
            "factiontop-settings",
            "tooltips",
            "show",
            "map",
            "list",
            "faction-raid-status",
            "baseregion-notification",
            "help-settings"
    };

    private static final String[] MENU_SECTIONS = {
            "buttons",
            "dashboard",
            "confirm-items",
            "shop-settings",
            "warp-settings",
            "fly-settings",
            "alt-settings",
            "log-settings",
            "upgrade-settings",
            "roster-settings",
            "disguise-settings",
            "player-settings",
            "tntfill-settings",
            "vault-settings",
            "raidtimer-settings",
            "raidclaims-settings",
            "strike-settings",
            "shield-settings",
            "perm-settings",
            "inventorysee-settings",
            "mission-settings",
            "corner-settings"
    };

    private static AtlasConfig instance;

    private final FactionsPlugin owner;
    private final Map<String, FileConfiguration> configurations = new HashMap<>();
    private final Set<String> changedConfigurations = new HashSet<>();
    private final Map<Class<? extends ConfigAdapter>, ConfigAdapter> adapters = new HashMap<>();

    @Getter
    private volatile PluginSettings plugin = new PluginSettings();

    @Getter
    private volatile FactionSettings faction = new FactionSettings();

    @Getter
    private volatile ActivitySettings activity = new ActivitySettings();

    @Getter
    private volatile FlySettings fly = new FlySettings();

    @Getter
    private volatile RaidSettings raid = new RaidSettings();

    @Getter
    private volatile FactionTopSettings factionTop = new FactionTopSettings();

    @Getter
    private volatile UpgradeSettings upgrade = new UpgradeSettings();

    @Getter
    private volatile MenuSettings menu = new MenuSettings();

    private AtlasConfig(FactionsPlugin owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
    }

    public static AtlasConfig getInstance() {
        AtlasConfig current = instance;

        if (current == null) {
            throw new IllegalStateException("AtlasConfig is not initialized or has already shut down.");
        }

        return current;
    }

    public static void initialize(FactionsPlugin plugin) {
        if (instance != null) throw new IllegalStateException("AtlasConfig has already been initialized.");

        AtlasConfig configuration = new AtlasConfig(plugin);
        configuration.reload();
        instance = configuration;
    }

    public static void shutdown() {
        instance = null;
    }

    public synchronized void reload() {
        Map<String, FileConfiguration> previousConfigurations = new HashMap<>(configurations);

        try {
            owner.reloadConfig();

            configurations.clear();
            changedConfigurations.clear();
            configurations.put(MAIN_CONFIG, owner.getConfig());

            prepareCategory(
                    FACTIONS_CONFIG,
                    FACTION_SECTIONS,
                    bundledConfiguration(FACTIONS_CONFIG)
            );
            prepareCategory(
                    MENUS_CONFIG,
                    MENU_SECTIONS,
                    bundledConfiguration(MENUS_CONFIG)
            );

            updateBundledLabels();
            PluginSettings loadedPlugin = load(new PluginSettings());
            FactionSettings loadedFaction = load(new FactionSettings());
            ActivitySettings loadedActivity = load(new ActivitySettings());
            try {
                loadedActivity.validate();
            } catch (RuntimeException invalid) {
                throw new ConfigLoadException(FACTIONS_CONFIG, "member-stats", invalid);
            }
            FlySettings loadedFly = load(new FlySettings());
            RaidSettings loadedRaid = load(new RaidSettings());
            FactionTopSettings loadedFactionTop = load(new FactionTopSettings());
            UpgradeSettings loadedUpgrade = load(new UpgradeSettings());
            MenuSettings loadedMenu = load(new MenuSettings());

            normalizePluginSettings(loadedPlugin);
            normalizeFactionTopSettings(loadedFactionTop);
            saveChanges();

            if (!ItemLibrary.getInstance().reload(configuration(MENUS_CONFIG))) {
                throw new ConfigLoadException(
                        MENUS_CONFIG,
                        "configured-items",
                        new IllegalStateException("Item library rejected the configuration.")
                );
            }

            overlayCategories();

            this.plugin = loadedPlugin;
            this.faction = loadedFaction;
            this.fly = loadedFly;
            this.raid = loadedRaid;
            this.factionTop = loadedFactionTop;
            if (instance == this) ValueData.invalidateMeasurements();
            this.upgrade = loadedUpgrade;
            this.menu = loadedMenu;
            this.activity = loadedActivity;
            if (instance == this) owner.refreshActivity(loadedActivity);
        } catch (RuntimeException failure) {
            changedConfigurations.clear();
            restoreConfigurations(previousConfigurations);
            ConfigLoadException configFailure = failure instanceof ConfigLoadException
                    ? (ConfigLoadException) failure
                    : new ConfigLoadException(MAIN_CONFIG, "<file>", failure);
            String action = instance == this
                    ? " Keeping the previous in-memory settings."
                    : " Plugin startup cannot continue.";

            owner.getLogger().log(
                    Level.SEVERE,
                    "Unable to load " + configFailure.getFileName() + " at "
                            + configFailure.getPath() + '.' + action,
                    configFailure.getCause()
            );

            if (instance != this) throw configFailure;
        }
    }

    public synchronized void setGrace(boolean enabled) {
        updateFactionSetting("grace", enabled);
    }

    public synchronized void setSotw(boolean enabled) {
        updateFactionSetting("sotw", enabled);
    }

    public synchronized void setSpawnerLock(boolean enabled) {
        updateFactionSetting("spawnerLock", enabled);
    }

    public synchronized void setShieldLock(boolean enabled) {
        updateFactionSetting("shieldLock", enabled);
    }

    private <T> T load(T settings) {
        for (Field field : settings.getClass().getDeclaredFields()) {
            ConfigValue configValue = field.getAnnotation(ConfigValue.class);
            if (configValue == null) continue;

            field.setAccessible(true);

            try {
                Object defaultValue = immutableCopy(field.get(settings));
                FileConfiguration config = configuration(configValue.file());

                if (configValue.writeDefault()) {
                    setDefault(configValue.file(), config, configValue.value(), defaultValue);
                }

                Object loaded = adapter(configValue.adapter()).read(
                        owner,
                        config,
                        field,
                        configValue.value(),
                        defaultValue
                );
                field.set(settings, immutableCopy(loaded));
            } catch (RuntimeException | IllegalAccessException exception) {
                throw new ConfigLoadException(configValue.file(), configValue.value(), exception);
            }
        }

        return settings;
    }

    private ConfigAdapter adapter(Class<? extends ConfigAdapter> adapterType) {
        ConfigAdapter adapter = adapters.get(adapterType);
        if (adapter != null) return adapter;

        try {
            adapter = adapterType.getDeclaredConstructor().newInstance();
            adapters.put(adapterType, adapter);
            return adapter;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Unable to initialize configuration adapter " + adapterType.getName() + '.',
                    exception
            );
        }
    }

    private void updateBundledLabels() {
        String info = "raidclaims-settings.information-item.lore";
        String claim = "raidclaims-settings.claim-item";
        replaceLine(MENUS_CONFIG, info, "&7if you wish to &cno-longer&7 pay for the raid claim",
                "&7Temporary claims expire after &c<seconds> seconds&7.");
        replaceLine(MENUS_CONFIG, info, "&7they cost &c<cost> &7and are a radius of &c<radius> &7by &c<radius>",
                "&7Your faction can claim &c<remaining> &7more raid chunks.");
        if ("&c&lPurchase a Claim".equals(configuration(MENUS_CONFIG).getString(claim + ".title"))) {
            setValue(MENUS_CONFIG, claim + ".title", "&c&lCreate Raid Claims");
        }
        replaceLine(MENUS_CONFIG, claim + ".lore", "&7Covert the area you are standing currently into a",
                "&7Start at &c<x>, <z> &7in &c<world>&7.");
        replaceLine(MENUS_CONFIG, claim + ".lore", "&cRaid Claim &7by clicking this button to purchase",
                "&7Claiming stops at the first blocked chunk.");
        replaceLine(MENUS_CONFIG, claim + ".lore", "&7Cost: &c<cost> &7for 1 hour",
                "&7Duration: &c<seconds> seconds");
        replaceLine(MENUS_CONFIG, claim + ".lore", "&7Size: &c<radius> &7by &c<radius> &7chunks",
                "&7Remaining allowance: &c<remaining> chunks");
        replaceLine(MENUS_CONFIG, "log-settings.RAID.panel.lore", "&e&l* &fValue lost during a raid",
                "&e&l* &fDefender value at raid start");
        replaceLine(MENUS_CONFIG, "log-settings.RAID.log-item.lore", "&6&l* &eValue: &c-&2$&a<amount>",
                "&6&l* &eOpening value: &a<opening-value>");
        replaceLine(FACTIONS_CONFIG, "factiontop-settings.message.tooltip", "&fTotal 24 hour change $&a<value-overview>",
                "&fChange since last scan $&a<value-overview>");
        replaceLine(FACTIONS_CONFIG, "factiontop-settings.message.tooltip", "&fSpawner Value: &6$<value>",
                "&fCurrent Value: &6$<value>");
    }

    private void replaceLine(String file, String path, String previous, String replacement) {
        List<String> lines = configuration(file).getStringList(path);
        if (Collections.replaceAll(lines, previous, replacement)) setValue(file, path, lines);
    }

    private void normalizePluginSettings(PluginSettings settings) {
        String pluginName = settings.getPluginName().trim();

        if (pluginName.isEmpty()) {
            pluginName = "AtlasFactions";
            setValue(MAIN_CONFIG, "plugin-name", pluginName);
        }

        if (configuration(MAIN_CONFIG).contains("license-key")) {
            setValue(MAIN_CONFIG, "license-key", null);
        }
        setField(settings, "pluginName", pluginName);
    }

    private void normalizeFactionTopSettings(FactionTopSettings settings) {
        if (settings.getChunksPerTick() <= 0) setField(settings, "chunksPerTick", 1);
        if (settings.getTimeElapsedMillis() <= 0) setField(settings, "timeElapsedMillis", 1L);
        if (settings.getEntries() <= 0) setField(settings, "entries", 1);
    }

    private void updateFactionSetting(String fieldName, boolean value) {
        Field field = field(FactionSettings.class, fieldName);
        ConfigValue configValue = field.getAnnotation(ConfigValue.class);

        if (configValue == null) {
            throw new IllegalArgumentException("Field " + fieldName + " is not a configuration value.");
        }

        setValue(configValue.file(), configValue.value(), value);
        saveChanges();
        this.faction = load(new FactionSettings());
        owner.getConfig().set(configValue.value(), value);
    }

    private Field field(Class<?> type, String name) {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException exception) {
            throw new IllegalArgumentException("Unknown configuration field " + name + '.', exception);
        }
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            field(target.getClass(), fieldName).set(target, value);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Unable to update configuration field " + fieldName + '.', exception);
        }
    }

    private FileConfiguration configuration(String fileName) {
        FileConfiguration config = configurations.get(fileName);
        if (config != null) return config;

        File file = new File(owner.getDataFolder(), fileName);
        YamlConfiguration loaded = new YamlConfiguration();

        if (file.isFile()) {
            try {
                loaded.load(file);
            } catch (IOException | InvalidConfigurationException exception) {
                throw new ConfigLoadException(fileName, "<file>", exception);
            }
        }

        config = loaded;
        configurations.put(fileName, config);
        return config;
    }

    private FileConfiguration bundledConfiguration(String fileName) {
        InputStream stream = owner.getResource(fileName);

        if (stream == null) {
            throw new ConfigLoadException(
                    fileName,
                    "<resource>",
                    new IllegalStateException("Bundled configuration is missing.")
            );
        }

        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException exception) {
            throw new ConfigLoadException(fileName, "<resource>", exception);
        }
    }

    private void prepareCategory(String fileName, String[] sections, FileConfiguration bundled) {
        File file = new File(owner.getDataFolder(), fileName);
        boolean existing = file.isFile();
        boolean legacy = hasAnyPath(configuration(MAIN_CONFIG), sections);

        if (!existing && !legacy) {
            try {
                owner.saveResource(fileName, false);
            } catch (IllegalArgumentException exception) {
                throw new ConfigLoadException(fileName, "<resource>", exception);
            }
        }

        FileConfiguration target = configuration(fileName);
        boolean changed = false;

        if (!existing && legacy) {
            target.options().header(
                    fileName.equals(FACTIONS_CONFIG)
                            ? "AtlasFactions gameplay and feature settings."
                            : "AtlasFactions menu layouts and configured items."
            );

            for (String section : sections) {
                changed |= copyPath(configuration(MAIN_CONFIG), target, section, true);
            }
        }

        for (String section : sections) {
            changed |= copyPath(bundled, target, section, false);
        }

        if (changed) changedConfigurations.add(fileName);
    }

    private boolean hasAnyPath(FileConfiguration config, String[] paths) {
        for (String path : paths) {
            if (config.get(path, null) != null) return true;
        }

        return false;
    }

    private boolean copyPath(
            FileConfiguration source,
            FileConfiguration target,
            String path,
            boolean overwrite
    ) {
        ConfigurationSection section = source.getConfigurationSection(path);

        if (section == null) {
            Object value = source.get(path, null);
            if (value == null || (!overwrite && target.get(path, null) != null)) return false;

            target.set(path, value);
            return true;
        }

        boolean changed = false;

        if (overwrite && target.isSet(path)) {
            target.set(path, null);
            changed = true;
        }

        // Configured phase thresholds and offers are complete lists. Merging individual
        // defaults could extend a custom timer or supply a missing price or command.
        boolean customPhases = !overwrite && path.equals("raidtimer-settings") && target.isSet(path + ".phases");
        boolean customOffers = !overwrite && path.equals("shop-settings") && target.isSet(path + ".items");
        for (Map.Entry<String, Object> entry : section.getValues(true).entrySet()) {
            if (entry.getValue() instanceof ConfigurationSection) continue;
            if (customPhases && entry.getKey().startsWith("phases.")) continue;
            if (customOffers && entry.getKey().startsWith("items.")) continue;

            String childPath = path + '.' + entry.getKey();
            if (!overwrite && target.get(childPath, null) != null) continue;

            target.set(childPath, entry.getValue());
            changed = true;
        }

        return changed;
    }

    private void overlayCategories() {
        FileConfiguration main = configuration(MAIN_CONFIG);
        overlayCategory(main, configuration(FACTIONS_CONFIG), FACTION_SECTIONS);
        overlayCategory(main, configuration(MENUS_CONFIG), MENU_SECTIONS);
    }

    private void overlayCategory(
            FileConfiguration main,
            FileConfiguration category,
            String[] sections
    ) {
        for (String section : sections) {
            main.set(section, null);
            copyPath(category, main, section, true);
        }
    }

    private void restoreConfigurations(Map<String, FileConfiguration> previous) {
        configurations.clear();
        configurations.putAll(previous);
        configurations.put(MAIN_CONFIG, owner.getConfig());

        if (previous.containsKey(FACTIONS_CONFIG) && previous.containsKey(MENUS_CONFIG)) {
            overlayCategories();
        }
    }

    private void setDefault(String fileName, FileConfiguration config, String path, Object value) {
        if (config.get(path, null) != null) return;

        config.set(path, value);
        changedConfigurations.add(fileName);
    }

    private void setValue(String fileName, String path, Object value) {
        configuration(fileName).set(path, value);
        changedConfigurations.add(fileName);
    }

    private void saveChanges() {
        for (String fileName : changedConfigurations) {
            if (MAIN_CONFIG.equals(fileName)) {
                owner.saveConfig();
                continue;
            }

            File directory = owner.getDataFolder();
            if (!directory.isDirectory() && !directory.mkdirs()) {
                throw new IllegalStateException("Unable to create plugin configuration directory.");
            }

            try {
                configurations.get(fileName).save(new File(directory, fileName));
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to save " + fileName + '.', exception);
            }
        }

        changedConfigurations.clear();
    }

    private Object immutableCopy(Object value) {
        if (value instanceof ItemStack) return ((ItemStack) value).clone();

        if (value instanceof List) {
            List<Object> values = new ArrayList<>();
            for (Object element : (List<?>) value) values.add(immutableCopy(element));
            return Collections.unmodifiableList(values);
        }

        if (value instanceof Set) {
            Set<Object> values = new LinkedHashSet<>();
            for (Object element : (Set<?>) value) values.add(immutableCopy(element));
            return Collections.unmodifiableSet(values);
        }

        if (value instanceof SortedMap) {
            SortedMap<Object, Object> values = new TreeMap<>();
            for (Map.Entry<?, ?> entry : ((SortedMap<?, ?>) value).entrySet()) {
                values.put(immutableCopy(entry.getKey()), immutableCopy(entry.getValue()));
            }
            return Collections.unmodifiableSortedMap(values);
        }

        if (value instanceof Map) {
            Map<Object, Object> values = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                values.put(immutableCopy(entry.getKey()), immutableCopy(entry.getValue()));
            }
            return Collections.unmodifiableMap(values);
        }

        return value;
    }

    @Getter
    private static final class ConfigLoadException extends RuntimeException {

        private final String fileName;
        private final String path;

        private ConfigLoadException(String fileName, String path, Throwable cause) {
            super(cause);
            this.fileName = fileName;
            this.path = path;
        }
    }
}
