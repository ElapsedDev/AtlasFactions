package com.massivecraft.factions.modules.competition;

import lombok.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Only completed competitive scans enter the record. Live estimates stay in FactionValue. */
public final class TopHistory {

    private final List<Sample> samples = new ArrayList<>();
    private long peak;
    private long leadMillis;
    private transient Summary cached;
    private transient int cachedGap;

    @Value
    public static class Sample {
        long time;
        long score;
        int rank;
    }

    @Value
    public static class Summary {
        Sample latest;
        long peak;
        long leadMillis;
        Long hour;
        Long day;
        Integer movement;

        public Long metric(String category) {
            switch (category) {
                case "hour": return hour;
                case "day": return day;
                case "peak": return peak;
                case "lead": return leadMillis;
                default: return latest.getScore();
            }
        }
    }

    // Check the entire round before advancing any team's history or the leadership clock.
    synchronized boolean accepts(long time) {
        return time > 0 && (samples.isEmpty() || time > samples.get(0).time);
    }

    public synchronized void record(long time, long score, int rank, long lead, int limit) {
        if (!accepts(time) || score < 0 || rank < 1 || lead < 0 || limit < 2 || limit > 720) return;
        cached = null;
        peak = Math.max(peak, score);
        leadMillis += lead;
        samples.add(0, new Sample(time, score, rank));
        if (samples.size() > limit) samples.subList(limit, samples.size()).clear();
    }

    public synchronized List<Sample> recent(int limit) {
        return new ArrayList<>(samples.subList(0, Math.min(limit, samples.size())));
    }

    public synchronized Summary summary(int maxGapSeconds) {
        if (samples.isEmpty()) return null;
        if (cached != null && cachedGap == maxGapSeconds) return cached;
        cachedGap = maxGapSeconds;
        Sample last = samples.get(0);
        long gap = TimeUnit.SECONDS.toMillis(maxGapSeconds);
        cached = new Summary(last, peak, leadMillis, change(last, 1, gap), change(last, 24, gap),
                samples.size() > 1 ? samples.get(1).rank - last.rank : null);
        return cached;
    }

    private Long change(Sample last, int hours, long gap) {
        long cutoff = last.time - TimeUnit.HOURS.toMillis(hours);
        for (Sample point : samples) {
            if (point.time <= cutoff) return cutoff - point.time <= gap ? last.score - point.score : null;
        }
        return null;
    }

    public synchronized TopHistory copy() {
        TopHistory copy = new TopHistory();
        copy.samples.addAll(samples);
        copy.peak = peak;
        copy.leadMillis = leadMillis;
        return copy;
    }

    public synchronized boolean isEmpty() {
        return samples.isEmpty();
    }

    public boolean isValid() {
        if (samples == null || samples.isEmpty() || samples.size() > 720 || peak < 0 || leadMillis < 0) return false;
        long previous = Long.MAX_VALUE;
        for (Sample sample : samples) {
            if (sample == null || sample.time <= 0 || sample.time >= previous || sample.rank < 1
                    || sample.score < 0 || sample.score > peak) return false;
            previous = sample.time;
        }
        return leadMillis <= samples.get(0).time;
    }
}
