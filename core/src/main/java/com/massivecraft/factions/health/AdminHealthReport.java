package com.massivecraft.factions.health;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.integration.combat.CombatHook;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.integration.placeholders.PlaceholderHook;
import com.massivecraft.factions.integration.printer.PrinterHook;
import com.massivecraft.factions.integration.regions.RegionHook;
import com.massivecraft.factions.integration.spawners.SpawnerHook;
import com.massivecraft.factions.lifecycle.LifecycleResources;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.AsyncExecutor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class AdminHealthReport {

    private static final int MAX_DETAIL_LENGTH = 180;

    private final State state;
    private final List<Section> sections;

    private AdminHealthReport(State state, List<Section> sections) {
        this.state = state;
        this.sections = Collections.unmodifiableList(new ArrayList<>(sections));
    }

    public static AdminHealthReport capture(FactionsPlugin plugin) {
        if (plugin == null) throw new NullPointerException("plugin");

        ReportBuilder report = new ReportBuilder();
        CompatibilityAdapter compatibility = Compatibility.get();
        PlatformRuntime platform = Platform.get();
        ServerEnvironment environment = compatibility.getEnvironment();

        SectionBuilder runtime = report.section("Runtime");
        runtime.add("Plugin", plugin.getDescription().getFullName(), Severity.NORMAL);
        runtime.add("Lifecycle", plugin.getLifecycle().getState().name(),
                plugin.getLifecycle().getState() == LifecycleResources.State.RUNNING
                        ? Severity.NORMAL
                        : Severity.FAILURE);
        runtime.add("Distribution", compatibility.getDistribution(), Severity.NORMAL);
        runtime.add("Adapter", compatibility.getId(), Severity.NORMAL);
        runtime.add("Platform", String.join(" + ", platform.getLayers()), Severity.NORMAL);
        runtime.add("Server", environment.getServerName() + " "
                + value(environment.getMinecraftVersion()), Severity.NORMAL);
        runtime.add("Java", Integer.toString(environment.getJavaVersion()), Severity.NORMAL);
        runtime.add("NMS", environment.getNmsRevision(), Severity.NORMAL);

        SectionBuilder storage = report.section("Storage");
        storage.add("Backend", plugin.getBackend().getName(), Severity.NORMAL);
        storage.add("Format", plugin.getPersist().getFormat(), Severity.NORMAL);
        storage.add("Writer", plugin.getPersist().isAccepting() ? "ACCEPTING" : "CLOSED",
                plugin.getPersist().isAccepting() ? Severity.NORMAL : Severity.FAILURE);
        storage.add("Pending writes", Integer.toString(plugin.getPersist().getPendingWriteCount()),
                Severity.NORMAL);
        storage.add("Factions in memory",
                Integer.toString(Factions.getInstance().getAllFactions().size()), Severity.NORMAL);
        storage.add("Players in memory",
                Integer.toString(FPlayers.getInstance().getAllFPlayers().size()), Severity.NORMAL);

        SectionBuilder work = report.section("Work");
        work.add("Scheduler tasks", Integer.toString(plugin.getTaskScheduler().getActiveTaskCount()),
                Severity.NORMAL);
        work.add("Executors", plugin.getManagedExecutors().isAccepting() ? "ACCEPTING" : "CLOSED",
                plugin.getManagedExecutors().isAccepting() ? Severity.NORMAL : Severity.FAILURE);
        for (AsyncExecutor.Lane lane : AsyncExecutor.Lane.values()) {
            work.add(lane.name() + " queue",
                    Integer.toString(plugin.getManagedExecutors().getPendingTaskCount(lane)),
                    Severity.NORMAL);
        }

        SectionBuilder capabilities = report.section("Capabilities");
        for (Map.Entry<String, String> capability : compatibility.getCapabilities().entrySet()) {
            capabilities.add(capability.getKey(), capability.getValue(), Severity.NORMAL);
        }
        for (Map.Entry<String, String> limitation : compatibility.getLimitations().entrySet()) {
            capabilities.add(
                    limitation.getKey(),
                    "UNAVAILABLE - " + limitation.getValue(),
                    Severity.LIMITATION
            );
        }
        for (Map.Entry<String, String> capability : platform.getCapabilities().entrySet()) {
            capabilities.add(capability.getKey(), capability.getValue(), Severity.NORMAL);
        }
        for (Map.Entry<String, String> limitation : platform.getLimitations().entrySet()) {
            capabilities.add(
                    limitation.getKey(),
                    "UNAVAILABLE - " + limitation.getValue(),
                    Severity.LIMITATION
            );
        }

        SectionBuilder integrations = report.section("Integrations");
        addIntegration(integrations, PermissionHook.getStatus());
        addIntegration(integrations, EconomyHook.getStatus());
        addIntegration(integrations, RegionHook.getStatus());
        addIntegration(integrations, CombatHook.getStatus());
        addIntegration(integrations, PlaceholderHook.getStatus());
        addIntegration(integrations, EssentialsHook.getStatus());
        addIntegration(integrations, SpawnerHook.getStatus());
        addIntegration(integrations, BlockHistoryHook.getStatus());
        addIntegration(integrations, PrinterHook.getStatus());

        return report.build();
    }

    private static void addIntegration(SectionBuilder section, IntegrationStatus status) {
        IntegrationState state = status.getState();
        Severity severity;
        if (state == IntegrationState.FAILED
                || state == IntegrationState.UNSUPPORTED
                || state == IntegrationState.NOT_INITIALIZED) {
            severity = Severity.WARNING;
        } else if (state == IntegrationState.ABSENT || state == IntegrationState.DISABLED) {
            severity = Severity.LIMITATION;
        } else {
            severity = Severity.NORMAL;
        }
        StringBuilder value = new StringBuilder(state.name());

        if (!status.getDependencyName().isEmpty()) {
            value.append(" - ").append(status.getDependencyName());
            if (!status.getDependencyVersion().isEmpty()) {
                value.append(' ').append(status.getDependencyVersion());
            }
        }
        if (!status.getAdapterId().isEmpty()) {
            value.append(" [").append(status.getAdapterId()).append(']');
        }
        if (!status.getDetail().isEmpty()) {
            value.append(" - ").append(status.getDetail());
        }

        section.add(status.getIntegrationId(), value.toString(), severity);
    }

    private static String value(Object value) {
        return value == null ? "unknown" : value.toString();
    }

    private static String sanitize(String value) {
        String clean = value == null ? "unknown" : value
                .replace('\n', ' ')
                .replace('\r', ' ')
                .replace('\t', ' ')
                .trim();

        if (clean.length() <= MAX_DETAIL_LENGTH) return clean;
        return clean.substring(0, MAX_DETAIL_LENGTH - 3) + "...";
    }

    public State getState() {
        return state;
    }

    public List<Section> getSections() {
        return sections;
    }

    public enum State {
        HEALTHY,
        DEGRADED,
        UNHEALTHY
    }

    public enum Severity {
        NORMAL,
        LIMITATION,
        WARNING,
        FAILURE
    }

    public static final class Section {

        private final String name;
        private final List<Entry> entries;

        private Section(String name, List<Entry> entries) {
            this.name = name;
            this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        }

        public String getName() {
            return name;
        }

        public List<Entry> getEntries() {
            return entries;
        }
    }

    public static final class Entry {

        private final String label;
        private final String value;
        private final Severity severity;

        private Entry(String label, String value, Severity severity) {
            this.label = label;
            this.value = value;
            this.severity = severity;
        }

        public String getLabel() {
            return label;
        }

        public String getValue() {
            return value;
        }

        public Severity getSeverity() {
            return severity;
        }
    }

    private static final class ReportBuilder {

        private final List<SectionBuilder> sections = new ArrayList<>();

        private SectionBuilder section(String name) {
            SectionBuilder section = new SectionBuilder(name);
            sections.add(section);
            return section;
        }

        private AdminHealthReport build() {
            List<Section> result = new ArrayList<>();
            State state = State.HEALTHY;

            for (SectionBuilder section : sections) {
                result.add(section.build());
                for (Entry entry : section.entries) {
                    if (entry.severity == Severity.FAILURE) {
                        state = State.UNHEALTHY;
                    } else if (entry.severity == Severity.WARNING && state == State.HEALTHY) {
                        state = State.DEGRADED;
                    }
                }
            }

            return new AdminHealthReport(state, result);
        }
    }

    private static final class SectionBuilder {

        private final String name;
        private final List<Entry> entries = new ArrayList<>();

        private SectionBuilder(String name) {
            this.name = sanitize(name);
        }

        private void add(String label, String value, Severity severity) {
            entries.add(new Entry(sanitize(label), sanitize(value), severity));
        }

        private Section build() {
            return new Section(name, entries);
        }
    }
}
