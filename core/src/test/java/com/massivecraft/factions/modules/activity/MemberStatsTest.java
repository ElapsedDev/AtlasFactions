package com.massivecraft.factions.modules.activity;

import com.massivecraft.factions.config.settings.ActivitySettings;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberStatsTest {

    private static final long MONDAY = Instant.parse("2025-01-06T00:00:00Z").toEpochMilli();
    private final ActivitySettings settings = new ActivitySettings();
    private final MemberStats stats = new MemberStats(settings);

    @Test
    void aDelayedSaveCannotRollBackNewerBucketsOrPersistNegativeTime() {
        stats.start(settings, MONDAY - 2000);
        stats.record(settings, MONDAY + 400, ActivityMetric.KILLS, 2);
        MemberStats saved = stats.copy(MONDAY - 500);
        assertTrue(saved.isValid());
        assertCounts(saved, ActivityPeriod.DAILY, 2, 0);
        assertCounts(saved, ActivityPeriod.WEEKLY, 2, 0);
        assertCounts(saved, ActivityPeriod.SEASON, 2, 1500);
        assertCounts(stats, ActivityPeriod.DAILY, 2, 1000);
        assertCounts(stats, ActivityPeriod.WEEKLY, 2, 1000);
        assertCounts(stats, ActivityPeriod.SEASON, 2, 3000);
    }

    @Test
    void aStaleMenuRefreshCannotEraseNewDayOrWeekProgress() {
        stats.start(settings, MONDAY - 2000);
        stats.record(settings, MONDAY + 400, ActivityMetric.KILLS, 2);
        stats.snapshot(settings, MONDAY - 500, ActivityPeriod.WEEKLY);
        assertCounts(stats, ActivityPeriod.DAILY, 2, 1000);
        assertCounts(stats, ActivityPeriod.WEEKLY, 2, 1000);
        assertCounts(stats, ActivityPeriod.SEASON, 2, 3000);
    }

    @Test
    void delayedEventsCountOnlyInPeriodsThatStillContainThem() {
        stats.record(settings, MONDAY + 400, ActivityMetric.KILLS, 2);
        stats.record(settings, MONDAY - 500, ActivityMetric.KILLS, 1);
        assertCounts(stats, ActivityPeriod.DAILY, 2, 0);
        assertCounts(stats, ActivityPeriod.WEEKLY, 2, 0);
        assertCounts(stats, ActivityPeriod.SEASON, 3, 0);

        long tuesday = MONDAY + 86400000;
        stats.record(settings, tuesday, ActivityMetric.KILLS, 4);
        stats.record(settings, tuesday - 500, ActivityMetric.KILLS, 1);
        assertEquals(4, stats.snapshot(settings, tuesday, ActivityPeriod.DAILY).get("kills").longValueExact());
        assertEquals(7, stats.snapshot(settings, tuesday, ActivityPeriod.WEEKLY).get("kills").longValueExact());
    }

    private void assertCounts(MemberStats source, ActivityPeriod period, long kills, long playtime) {
        Map<String, BigDecimal> values = source.snapshot(settings, MONDAY + 1000, period);
        assertEquals(kills, values.get("kills").longValueExact());
        assertEquals(playtime, values.get("playtime").longValueExact());
    }
}
