package com.massivecraft.factions;

import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.CompatibilityBootstrap;
import com.massivecraft.factions.commands.FCmdRoot;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.BukkitDomainSettings;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.FlySettings;
import com.massivecraft.factions.concurrent.ManagedExecutors;
import com.massivecraft.factions.databases.*;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.integration.combat.CombatHook;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.integration.placeholders.PlaceholderHook;
import com.massivecraft.factions.integration.printer.PrinterHook;
import com.massivecraft.factions.integration.regions.RegionHook;
import com.massivecraft.factions.integration.spawners.SpawnerHook;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.lifecycle.LifecycleResources;
import com.massivecraft.factions.listeners.*;
import com.massivecraft.factions.message.BukkitMessageDispatcher;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuListener;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.missions.listeners.MissionBukkitListener;
import com.massivecraft.factions.modules.permissions.BukkitPermissionPresentation;
import com.massivecraft.factions.modules.upgrades.listeners.UpgradeBukkitListener;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.backend.StorageProviders;
import com.massivecraft.factions.persist.store.backend.StorageRuntime;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.scheduler.TaskSchedulerWarmups;
import com.massivecraft.factions.tasks.*;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.DomainSettings;
import com.massivecraft.factions.message.MessageDispatcher;
import com.massivecraft.factions.spi.PermissionPresentation;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.spi.WarmupScheduler;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.TextUtil;
import com.massivecraft.factions.util.VisualizeUtil;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.io.FileUtils;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;
import java.util.logging.Level;


public class FactionsPlugin extends JavaPlugin {

    @Getter
    private static FactionsPlugin instance;

    @Getter
    private StorageRuntime persist;
    @Getter
    private TextUtil textUtil;

    @Getter
    private final String referenceCommand = "factions";

    @Getter
    private final Map<String, String> rawTags = new LinkedHashMap<>();

    @Getter
    @Setter
    private boolean grace;
    @Getter
    @Setter
    private boolean locked;

    // Commands
    @Getter
    private FCmdRoot baseCommand;

    @Getter
    private StorageBackend backend;

    @Getter
    private LifecycleResources lifecycle;

    @Getter
    private ManagedExecutors managedExecutors;

    @Getter
    private TaskScheduler taskScheduler;

    @Getter
    private final GatewayBridge gateway = new GatewayBridge(this);

    @Getter
    private volatile FlyParticles flyParticles;

    @Getter(AccessLevel.PACKAGE)
    private volatile TaskScheduler.TaskHandle factionTopTask;

    @Getter(AccessLevel.PACKAGE)
    private volatile TaskScheduler.TaskHandle flyControlTask;

    @Getter(AccessLevel.PACKAGE)
    private volatile TaskScheduler.TaskHandle flyParticleTask;

    private volatile TaskScheduler.TaskHandle trackerUpdateTask;
    private volatile TaskScheduler.TaskHandle trackerCacheTask;

    @Getter(AccessLevel.PACKAGE)
    private volatile PositionCheckUpdate positionCheckUpdate;

    private long factionTopIntervalTicks = -1L;

    private boolean configurationLoaded;
    private boolean persistentDataLoaded;

    @Override
    public void onEnable() {
        lifecycle = new LifecycleResources(getLogger());
        lifecycle.beginStartup();

        try {
            initializeLifecycleFoundation();
            TL.print(Level.INFO, "==========================================");

            saveDefaultConfig();
            HeadBuilder.initialize();
            lifecycle.register("head builder", HeadBuilder::shutdown);

            ItemLibrary.initialize(this);
            lifecycle.register("item library", ItemLibrary::shutdown);

            AtlasConfig.initialize(this);
            lifecycle.register("plugin configuration", AtlasConfig::shutdown);
            persist = StorageProviders.open(
                    AtlasConfig.getInstance().getPlugin().getStorageBackend(),
                    getDataFolder(),
                    getLogger(),
                    AtlasConfig.getInstance().getFaction().getChestTitle()
            );
            lifecycle.register("storage backend", persist::close);
            lifecycle.register("storage state", this::shutdownStorageState);
            backend = persist.getBackend();
            DomainSettings.install(new BukkitDomainSettings());
            PermissionPresentation.install(new BukkitPermissionPresentation());

            TL.print(Level.INFO, "Starting Factions " + this.getDescription().getVersion() + "...");
            TL.print(Level.INFO, "Using storage backend: " + backend.getName());
            this.initializeStorages();

            this.textUtil = new TextUtil();
            addRawTags();
            initTXT();

            TL.print(Level.INFO, "Loading up messages...");
            this.initializeMessages();

            TL.print(Level.INFO, "Loading integrations...");
            this.initializeIntegrations();
            configurationLoaded = true;

            TL.print(Level.INFO, "Loading persistent data...");
            ValueData.load();
            MiscData.load();
            persistentDataLoaded = true;

            TL.print(Level.INFO, "Loading listeners...");
            this.initializeListeners();
            HeadBuilder.getInstance().cacheOnlinePlayers();
            lifecycle.register("Bukkit listeners", () -> HandlerList.unregisterAll(this));

            TL.print(Level.INFO, "Setting up commands...");
            this.baseCommand = new FCmdRoot();
            PluginCommand rootCommand = Objects.requireNonNull(this.getCommand(referenceCommand));
            rootCommand.setExecutor(baseCommand);
            rootCommand.setTabCompleter(baseCommand);
            lifecycle.register("root command", () -> {
                rootCommand.setExecutor(null);
                rootCommand.setTabCompleter(null);
                baseCommand = null;
            });

            TL.print(Level.INFO, "Initializing tasks...");
            this.initializeTasks();

            TL.print(Level.INFO, "Running data storage checks...");
            runStorageChecks();

            lifecycle.markRunning();
            TL.print(Level.INFO, "==========================================");
        } catch (Throwable failure) {
            lifecycle.failStartup(failure);

            if (failure instanceof RuntimeException) throw (RuntimeException) failure;
            if (failure instanceof Error) throw (Error) failure;
            throw new IllegalStateException("AtlasFactions failed to start", failure);
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (lifecycle != null) lifecycle.shutdown();
    }

    private void shutdownSafely(String component, Runnable action) {
        try {
            action.run();
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Failed to save " + component + " during shutdown.", exception);
        }
    }

    public void initializeTasks() {
        lifecycle.register("runtime state", this::shutdownRuntimeState);
        lifecycle.register("scheduled tasks", taskScheduler::cancelAll);
        lifecycle.register("gateway sync", gateway::close);
        lifecycle.register("player visual state", this::shutdownPlayerVisualState);

        taskScheduler.runGlobalRepeating("shield-time-check", 20L, 20L, new ShieldTimeCheck());
        taskScheduler.runGlobalRepeating("menu-update", 20L, 20L, new MenuUpdate());
        taskScheduler.runGlobalRepeating("raid-timer-reminder", 20L, 20L * 30L, new RaidTimerReminder());
        taskScheduler.runGlobalRepeating("message-reminders", 20L, 20L * 60L, new MessageReminders());
        if (Platform.get().supportsEquipmentPackets()) {
            TrackerUpdate.initialize();
            trackerUpdateTask = taskScheduler.runGlobalRepeating(
                    "tracker-update",
                    20L,
                    1L,
                    new TrackerUpdate()
            );
            trackerCacheTask = taskScheduler.runGlobalRepeating(
                    "tracker-cache",
                    20L,
                    20L,
                    new TrackerCache()
            );
        }
        positionCheckUpdate = new PositionCheckUpdate();
        lifecycle.register("compass targets", positionCheckUpdate::shutdownNavigation);
        taskScheduler.runGlobalRepeating("position-check", 20L, 20L, positionCheckUpdate);
        taskScheduler.runGlobalRepeating("raid-timer-control", 20L, 20L, new RaidTimerControl());
        taskScheduler.runGlobalRepeating("raid-claim-control", 20L, 20L, new RaidClaimControlTask());

        taskScheduler.runGlobalRepeating("auto-save", 20L * 5L, 20L * 60L * 5L, new AutoSave());

        reconfigureTasks();
    }

    public void refreshActivity(ActivitySettings settings) {
        if (baseCommand == null) return;
        baseCommand.cmdActivity.updateRole(settings);
        baseCommand.cmdContributions.updateRole(settings);
        baseCommand.cmdLevels.updateRole(settings);
        baseCommand.cmdQuests.updateRole(settings);
        baseCommand.cmdAchievements.updateRole(settings);
        baseCommand.cmdPerks.updateRole(settings);
        baseCommand.cmdRaids.updateRole(settings);
        baseCommand.cmdCheck.updateRole(settings);
        baseCommand.cmdCheckWalls.requirements.role = baseCommand.cmdCheck.requirements.role;
        baseCommand.cmdCheckBuffers.requirements.role = baseCommand.cmdCheck.requirements.role;
        baseCommand.cmdChecks.updateRole(settings);
        baseCommand.cmdChecksTop.updateRole(settings);
        baseCommand.updateCoordinationRoles(AtlasConfig.getInstance().getCoordination());
        getServer().getOnlinePlayers().forEach(player ->
                MemberActivity.start(FPlayers.getInstance().getByPlayer(player), settings));
    }

    public synchronized void reconfigureTasks() {
        gateway.configure();
        FactionTopSettings factionTop = AtlasConfig.getInstance().getFactionTop();
        FlySettings fly = AtlasConfig.getInstance().getFly();
        FactionSettings faction = AtlasConfig.getInstance().getFaction();

        long factionTopInterval = Math.max(
                1L,
                factionTop.getUpdateIntervalMillis() / 50L
        );

        if (!factionTop.isEnabled()) {
            if (factionTopTask != null) factionTopTask.cancel();
            factionTopTask = null;
            factionTopIntervalTicks = -1L;
        } else if (factionTopTask == null
                || factionTopTask.isCancelled()
                || factionTopIntervalTicks != factionTopInterval) {
            if (factionTopTask != null) factionTopTask.cancel();

            factionTopTask = taskScheduler.runGlobalRepeating(
                    "faction-top-update",
                    factionTopInterval,
                    factionTopInterval,
                    () -> {

                        if (Cache.getInstance().isFactionTopUpdating()) return;

                        FactionTopUpdate.start();
                    }
            );
            factionTopIntervalTicks = factionTopInterval;
        }

        if (fly.isEnabled()) {
            if (flyControlTask == null || flyControlTask.isCancelled()) {
                flyControlTask = taskScheduler.runGlobalRepeating(
                        "fly-control",
                        20L,
                        20L,
                        new FlyControl()
                );
            }
        } else {
            stopFlyControlTask();
            FlyControl.disableAll(taskScheduler);
        }

        boolean particlesEnabled = fly.isEnabled()
                && fly.isParticlesEnabled()
                && Compatibility.get().supportsColoredDust();

        if (particlesEnabled) {
            if (flyParticleTask == null || flyParticleTask.isCancelled()) {
                FlyParticles particles = new FlyParticles();

                try {
                    flyParticleTask = taskScheduler.runGlobalRepeating(
                            "fly-particles",
                            20L,
                            1L,
                            particles
                    );
                    flyParticles = particles;
                } catch (RuntimeException | Error failure) {
                    particles.clear();
                    throw failure;
                }
            }
        } else {
            stopFlyParticleTask();
        }

        if (baseCommand != null) {
            baseCommand.cmdSeeChunk.reconfigure(
                    faction.isSeeChunkEnabled(),
                    faction.getSeeChunkIntervalTicks()
            );
        }
    }

    private synchronized void stopConfigurableTasks() {
        if (factionTopTask != null) factionTopTask.cancel();
        factionTopTask = null;
        factionTopIntervalTicks = -1L;

        stopFlyControlTask();
        stopFlyParticleTask();

        if (baseCommand != null) baseCommand.cmdSeeChunk.shutdown();
    }

    public void clearPlayerRuntimeState(FPlayer fPlayer) {
        if (fPlayer == null || fPlayer.getId() == null) return;

        Player player = fPlayer.getPlayer();
        UUID playerId = player == null ? null : player.getUniqueId();

        if (playerId == null) {
            try {
                playerId = UUID.fromString(fPlayer.getId());
            } catch (IllegalArgumentException exception) {
                return;
            }
        }

        if (flyParticles != null && player != null) flyParticles.removePlayer(player);

        fPlayer.setEnteringPassword(false, "");
        FlyControl.disableFly(fPlayer);
        TrackerUpdate.clearPlayer(playerId, Factions.getInstance());
        Menu.clearPlayer(playerId);
        FactionRegionListener.clearPlayer(playerId);

        if (positionCheckUpdate != null) {
            if (player != null) positionCheckUpdate.restoreCompass(player);
            positionCheckUpdate.clearPlayer(playerId);
        }
        if (baseCommand != null) baseCommand.cmdSeeChunk.removePlayer(playerId);
    }

    private void shutdownRuntimeState() {
        stopConfigurableTasks();

        if (positionCheckUpdate != null) positionCheckUpdate.clearAll();
        positionCheckUpdate = null;

        FlyControl.clearAll();
        TrackerUpdate.clearAll();
        FactionTopUpdate.clearAll();
        FactionRegionListener.clearAll();
        Menu.clearAll();
        VisualizeUtil.clearAll();
        Cache.getInstance().clearAll();
    }

    private void shutdownPlayerVisualState() {
        stopFlyControlTask();
        stopFlyParticleTask();
        stopTrackerTasks();

        FlyControl.shutdown(taskScheduler);
        TrackerUpdate.shutdown(taskScheduler);
    }

    private void stopTrackerTasks() {
        if (trackerUpdateTask != null) trackerUpdateTask.cancel();
        if (trackerCacheTask != null) trackerCacheTask.cancel();

        trackerUpdateTask = null;
        trackerCacheTask = null;
    }

    private void stopFlyControlTask() {
        if (flyControlTask != null) flyControlTask.cancel();
        flyControlTask = null;
    }

    private void stopFlyParticleTask() {
        if (flyParticleTask != null) flyParticleTask.cancel();
        flyParticleTask = null;

        if (flyParticles != null) flyParticles.clear();
        flyParticles = null;
    }

    private void initializeLifecycleFoundation() {
        instance = this;
        lifecycle.register("plugin instance", () -> instance = null);

        managedExecutors = new ManagedExecutors(getLogger());
        lifecycle.register("managed executors", managedExecutors::close);

        AsyncExecutor.install(managedExecutors);
        lifecycle.register("asynchronous execution provider", AsyncExecutor::reset);

        CompatibilityAdapter compatibility = CompatibilityBootstrap.initialize(this);
        lifecycle.register("server compatibility", () -> {
            try {
                compatibility.close();
            } finally {
                Compatibility.reset();
            }
        });

        PlatformRuntime platform = Platform.initialize(this);
        taskScheduler = platform.getTaskScheduler();
        lifecycle.register("server platform", () -> {
            try {
                platform.close();
            } finally {
                Platform.reset();
            }
        });

        MessageDispatcher.install(new BukkitMessageDispatcher(taskScheduler));
        WarmupScheduler.install(new TaskSchedulerWarmups(taskScheduler));
        lifecycle.register("platform services", () -> {
            DomainSettings.reset();
            MessageDispatcher.reset();
            PermissionPresentation.reset();
            WarmupScheduler.reset();
        });

    }

    private void shutdownStorageState() {
        shutdownSafely("factions", () -> Factions.shutdown(true));
        shutdownSafely("players", () -> FPlayers.shutdown(true));
        shutdownSafely("claims", () -> Board.shutdown(true));
        shutdownSafely("records", () -> Records.shutdown(true));
        shutdownSafely("faction data", () -> FactionData.shutdown(true));

        if (configurationLoaded) shutdownSafely("configuration", Conf::save);

        if (persistentDataLoaded) {
            shutdownSafely("values", ValueData::save);
            shutdownSafely("miscellaneous data", MiscData::save);
        }

        Cache.shutdown();
    }

    public void initializeIntegrations() {
        Conf.load();
        lifecycle.register("block-history integration", BlockHistoryHook::reset);
        BlockHistoryHook.integrate(this);
        lifecycle.register("printer integration", PrinterHook::reset);
        PrinterHook.integrate(this);
        lifecycle.register("spawner integration", SpawnerHook::reset);
        SpawnerHook.integrate(this);
        lifecycle.register("combat integration", CombatHook::reset);
        CombatHook.integrate(this);
        lifecycle.register("placeholder integration", PlaceholderHook::reset);
        PlaceholderHook.integrate(this);
        lifecycle.register("permission integration", PermissionHook::reset);
        PermissionHook.integrate(this);
        lifecycle.register("economy integration", EconomyHook::reset);
        EconomyHook.integrate(this);
        lifecycle.register("region integration", RegionHook::reset);
        RegionHook.integrate(this);
        lifecycle.register("Essentials integration", EssentialsHook::reset);
        EssentialsHook.integrate(this);
    }

    public void initializeStorages() {

        StorageBackend storageBackend = getBackend();

        if (storageBackend == null) {
            throw new IllegalStateException("Storage backend must be selected before manager initialization.");
        }

        Factions.initialize(storageBackend.createFactionsStore());
        FPlayers.initialize(storageBackend.createFPlayersStore());
        Board.initialize();
        Records.initialize();
        FactionData.initialize();
        Cache.initialize();
    }

    public void saveStorages() {

        Factions.getInstance().save();
        FPlayers.getInstance().save();
        Board.getInstance().save();
        Records.getInstance().save();
        FactionData.getInstance().save();
    }

    public void runStorageChecks() {

        int repairedPlayers = 0;

        for (FPlayer fPlayer : FPlayers.getInstance().getAllFPlayers()) {

            String factionId = fPlayer.getFactionId();

            if (factionId == null || !Factions.getInstance().isValidFactionId(factionId)) {

                TL.print(Level.WARNING,"Resetting invalid faction reference for player " + fPlayer.getId() + ": " + factionId);

                fPlayer.resetFactionData(false);
                repairedPlayers++;
            }
        }

        Board board = Board.getInstance();
        board.clean();
        int removedBaseChunks = 0;

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction.isSystemFaction()) continue;

            // Older saves carry a display name, but focus belongs to the current player session.
            if (TrackerUpdate.getFocusedPlayer(faction.getId()) == null) faction.setFocused(null);

            // The board and factions can recover from different save points.
            Region base = faction.getBaseRegion();
            if (base != null) {
                for (ChunkCoordinates chunk : base.snapshotClaims()) {
                    FLocation location = new FLocation(chunk.getWorld(), chunk.getX(), chunk.getZ());
                    if (faction.getId().equals(board.getIdAt(location))) continue;
                    base.removeClaim(chunk);
                    removedBaseChunks++;
                }
            }

            faction.refreshFPlayers();
            Records.getInstance().setupRecords(faction);
        }

        if (repairedPlayers > 0) {
            FPlayers.getInstance().save(false);
        }

        if (removedBaseChunks > 0) {
            Factions.getInstance().save(false);
        }
        board.save(false);

        TL.print(Level.INFO, "Storage check complete. Repaired " + repairedPlayers
                + " invalid player faction reference(s). Removed " + removedBaseChunks + " unowned base chunk(s).");
    }

    public void initializeListeners() {

        // Register Event Handlers
        List<Listener> events = new ArrayList<>(Arrays.asList(
                new FactionsPlayerListener(),
                new FactionsChatListener(),
                new FactionsEntityListener(),
                new FactionsExplosionListener(),
                new FactionsExploitListener(),
                new FactionsBlockListener(),
                new UpgradeBukkitListener(),
                new MenuListener(),
                new MissionBukkitListener(),
                new FactionRegionListener(),
                new FactionCommandListener()
        ));

        for (Listener event : events) {
            getServer().getPluginManager().registerEvents(event, this);
        }
    }

    public void initializeMessages() {

        File file = new File(this.getDataFolder() + "/messages.yml");

        if (!file.isFile()) {
            File legacy = new File(this.getDataFolder() + "/lang.yml");

            try {
                if (legacy.isFile()) {
                    FileUtils.copyFile(legacy, file);
                    TL.print(Level.INFO, "Moved legacy lang.yml values to messages.yml.");
                } else {
                    saveResource("messages.yml", false);
                }
            } catch (IOException | IllegalArgumentException exception) {
                getLogger().log(Level.SEVERE, "Unable to prepare messages.yml.", exception);
                return;
            }
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        int count = 0;

        String alertFeedback = TL.COMMAND_ALERT_SENT.getPath();
        if ("&aYour faction was notified.".equals(config.getString(alertFeedback))) {
            config.set(alertFeedback, TL.COMMAND_ALERT_SENT.getDefault());
        }

        // Older files could store the success text at the parent of TAKE.DESCRIPTION.
        if (config.isString("COMMAND.CREDITS.TAKE")) {
            config.set(TL.COMMAND_CREDITS_TAKE.getPath(), config.getString("COMMAND.CREDITS.TAKE"));
        }

        for (TL messages : TL.values()) {

            if (config.getString(messages.getPath()) != null) {
                TL.print(Level.FINE, "Loaded message: " + messages.getPath());
                messages.setDefault(config.getString(messages.getPath()));
            } else {
                count++;
                config.set(messages.getPath(), messages.getDefault());
            }
        }

        if (count > 0) {
            TL.print(Level.INFO, "Added " + count + " new messages to messages.yml.");
            TL.print(Level.INFO, "You may want to review the new entries.");
        }

        try {
            config.save(file);
        } catch (IOException exception) {
            getLogger().log(Level.WARNING, "Failed to save messages.yml.", exception);
        }
    }

    public void addRawTags() {
        this.rawTags.put("l", "<green>"); // logo
        this.rawTags.put("a", "<gold>"); // art
        this.rawTags.put("n", "<silver>"); // notice
        this.rawTags.put("i", "<yellow>"); // info
        this.rawTags.put("g", "<lime>"); // good
        this.rawTags.put("b", "<rose>"); // bad
        this.rawTags.put("h", "<pink>"); // highligh
        this.rawTags.put("c", "<aqua>"); // command
        this.rawTags.put("plugin", "<teal>"); // parameter
    }

    public void initTXT() {
        this.addRawTags();

        Type type = new TypeToken<Map<String, String>>() {}.getType();

        Map<String, String> tagsFromFile = this.persist.load(type, "tags");
        if (tagsFromFile != null) {
            this.rawTags.putAll(tagsFromFile);
        }
        this.persist.save(this.rawTags, "tags");

        for (Map.Entry<String, String> rawTag : this.rawTags.entrySet()) {
            this.textUtil.tags.put(rawTag.getKey(), TextUtil.parseColor(rawTag.getValue()));
        }
    }

}
