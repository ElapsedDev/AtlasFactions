package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.structure.Role;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Getter
public final class ActivitySettings {

    private static final List<String> DEFAULT_METRICS = Collections.unmodifiableList(Arrays.asList(
            "playtime", "kills", "deaths", "money-in", "money-out", "tnt-in", "tnt-out", "exp-in", "exp-out",
            "spawners", "missions", "raid-hits"));

    @ConfigValue(value = "commands.menu", file = "factions.yml")
    private boolean menuEnabled = true;

    @ConfigValue(value = "commands.activity", file = "factions.yml")
    private boolean activityEnabled = true;

    @ConfigValue(value = "commands.contributions", file = "factions.yml")
    private boolean contributionsEnabled = true;

    @ConfigValue(value = "member-stats.enabled", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "member-stats.include-alts", file = "factions.yml")
    private boolean includeAlts;

    @ConfigValue(value = "member-stats.season", file = "factions.yml")
    private String season = "default";

    @ConfigValue(value = "member-stats.time-zone", file = "factions.yml")
    private String timeZone = "UTC";

    @ConfigValue(value = "member-stats.default-period", file = "factions.yml")
    private String defaultPeriod = "weekly";

    @ConfigValue(value = "member-stats.activity-role", file = "factions.yml")
    private String activityRole = "recruit";

    @ConfigValue(value = "member-stats.contributions-role", file = "factions.yml")
    private String contributionsRole = "moderator";

    @ConfigValue(value = "member-stats.metrics", file = "factions.yml")
    private List<String> metrics = DEFAULT_METRICS;

    @ConfigValue(value = "member-stats.check-tracking", file = "factions.yml")
    private String checkTracking = "auto";

    private ZoneId zone = ZoneOffset.UTC;
    private ActivityPeriod period = ActivityPeriod.WEEKLY;
    private Role activityMinimum = Role.RECRUIT;
    private Role contributionsMinimum = Role.MODERATOR;
    @Getter(AccessLevel.NONE)
    private final EnumSet<ActivityMetric> tracked = EnumSet.allOf(ActivityMetric.class);

    public void validate() {
        zone = ZoneId.of(timeZone);
        period = ActivityPeriod.valueOf(defaultPeriod.toUpperCase(Locale.ROOT));
        activityMinimum = Role.fromString(activityRole);
        contributionsMinimum = Role.fromString(contributionsRole);
        if (activityMinimum == null || contributionsMinimum == null || season.trim().isEmpty()) {
            throw new IllegalArgumentException("Specify valid faction roles and a non-empty season.");
        }
        tracked.clear();
        for (String key : metrics) {
            tracked.add(ActivityMetric.valueOf(key.replace('-', '_').toUpperCase(Locale.ROOT)));
        }

        // Older builds parse every metrics entry as an enum. Keep new counters out of that list.
        String mode = checkTracking.toLowerCase(Locale.ROOT);
        if ("auto".equals(mode)) {
            if (!metrics.equals(DEFAULT_METRICS)) return;
            mode = "both";
        }
        switch (mode) {
            case "both":
                tracked.add(ActivityMetric.WALL_CHECKS);
                tracked.add(ActivityMetric.BUFFER_CHECKS);
                break;
            case "walls":
                tracked.add(ActivityMetric.WALL_CHECKS);
                break;
            case "buffers":
                tracked.add(ActivityMetric.BUFFER_CHECKS);
                break;
            case "none":
                break;
            default:
                throw new IllegalArgumentException("Use auto, both, walls, buffers or none for check-tracking.");
        }
    }

    public boolean tracks(ActivityMetric metric) {
        return enabled && tracked.contains(metric);
    }
}
