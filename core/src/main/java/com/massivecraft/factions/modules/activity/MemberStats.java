package com.massivecraft.factions.modules.activity;

import com.massivecraft.factions.config.settings.ActivitySettings;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Current calendar buckets for one member in one faction. Open sessions never survive a restart. */
public final class MemberStats {

    private String season;
    private long dayStart;
    private long weekStart;
    private final Map<String, BigDecimal> daily = new HashMap<>();
    private final Map<String, BigDecimal> weekly = new HashMap<>();
    private final Map<String, BigDecimal> total = new HashMap<>();
    private transient ActivitySettings session;
    private transient long since;

    private MemberStats() {
    }

    public MemberStats(ActivitySettings settings) {
        season = settings.getSeason();
    }

    public synchronized MemberStats copy(long now) {
        MemberStats copy = new MemberStats();
        copy.season = season;
        copy.dayStart = dayStart;
        copy.weekStart = weekStart;
        copy.daily.putAll(daily);
        copy.weekly.putAll(weekly);
        copy.total.putAll(total);
        // A save may have sampled the clock before a newer event acquired this lock.
        copy.since = since;
        copy.session = session;
        copy.stop(now);
        return copy;
    }

    public synchronized void start(ActivitySettings settings, long now) {
        stop(now);
        rotate(settings, now);
        if (settings.tracks(ActivityMetric.PLAYTIME)) {
            session = settings;
            since = now;
        }
    }

    public synchronized void stop(long now) {
        if (session != null && now > since) {
            rotate(session, now);
            addPlaytime(daily, dayStart, now);
            addPlaytime(weekly, weekStart, now);
            addPlaytime(total, since, now);
        }
        session = null;
    }

    private void addPlaytime(Map<String, BigDecimal> bucket, long boundary, long now) {
        long start = Math.max(since, boundary);
        if (now > start) add(bucket, ActivityMetric.PLAYTIME, BigDecimal.valueOf(now - start));
    }

    public synchronized void record(ActivitySettings settings, long now, ActivityMetric metric, double amount) {
        if (!settings.tracks(metric) || !Double.isFinite(amount) || amount <= 0) return;
        rotate(settings, now);
        BigDecimal accepted = BigDecimal.valueOf(amount);
        if (now >= dayStart) add(daily, metric, accepted);
        if (now >= weekStart) add(weekly, metric, accepted);
        add(total, metric, accepted);
    }

    public synchronized Map<String, BigDecimal> snapshot(ActivitySettings settings, long now, ActivityPeriod period) {
        boolean sameSeason = settings.getSeason().equals(season);
        long boundary = since;
        Map<String, BigDecimal> bucket = total;
        if (period != ActivityPeriod.SEASON) {
            LocalDate today = Instant.ofEpochMilli(now).atZone(settings.getZone()).toLocalDate();
            if (period == ActivityPeriod.DAILY) {
                boundary = today.atStartOfDay(settings.getZone()).toInstant().toEpochMilli();
                bucket = boundary == dayStart ? daily : Collections.emptyMap();
            } else {
                boundary = startOfWeek(settings, today);
                bucket = boundary == weekStart ? weekly : Collections.emptyMap();
            }
        }
        if (!sameSeason) bucket = Collections.emptyMap();
        Map<String, BigDecimal> result = new HashMap<>();
        for (ActivityMetric metric : ActivityMetric.values()) {
            if (settings.tracks(metric)) {
                result.put(metric.key(), bucket.getOrDefault(metric.key(), BigDecimal.ZERO));
            }
        }
        if (sameSeason && session != null && settings.tracks(ActivityMetric.PLAYTIME)) {
            addPlaytime(result, boundary, now);
        }
        return result;
    }

    private static void add(Map<String, BigDecimal> bucket, ActivityMetric metric, BigDecimal amount) {
        bucket.merge(metric.key(), amount, BigDecimal::add);
    }

    private static long startOfWeek(ActivitySettings settings, LocalDate today) {
        return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(settings.getZone()).toInstant().toEpochMilli();
    }

    private void rotate(ActivitySettings settings, long now) {
        LocalDate today = Instant.ofEpochMilli(now).atZone(settings.getZone()).toLocalDate();
        long day = today.atStartOfDay(settings.getZone()).toInstant().toEpochMilli();
        long week = startOfWeek(settings, today);
        boolean newSeason = !settings.getSeason().equals(season);
        // A late event can still belong to the current week or season, never a newer day.
        if (newSeason || (dayStart != day && now >= dayStart)) {
            daily.clear();
            dayStart = day;
        }
        if (newSeason || (weekStart != week && now >= weekStart)) {
            weekly.clear();
            weekStart = week;
        }
        if (newSeason) {
            total.clear();
            season = settings.getSeason();
            session = null;
        }
    }

    public synchronized boolean isValid() {
        return season != null && !season.trim().isEmpty() && valid(daily) && valid(weekly) && valid(total);
    }

    private static boolean valid(Map<String, BigDecimal> bucket) {
        if (bucket == null) return false;
        for (BigDecimal amount : bucket.values()) {
            // Bound expansion of untrusted exponents before a menu formats a number as plain text.
            if (amount == null || amount.signum() < 0 || Math.abs((long) amount.scale()) > 400
                    || amount.precision() > 800) return false;
        }
        return true;
    }
}
