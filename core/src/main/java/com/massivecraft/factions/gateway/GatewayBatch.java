package com.massivecraft.factions.gateway;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Detached wire data. Each page must carry the snapshot that authorizes its grants and events. */
final class GatewayBatch {

    final long capturedAt;
    final Map<String, Map<String, Object>> snapshots;
    final List<Map<String, String>> grants;
    final List<Map<String, Object>> events;
    final List<Map<String, Object>> top;
    final Map<String, Object> staff;

    GatewayBatch(Map<String, Map<String, Object>> snapshots, List<Map<String, String>> grants,
                 List<Map<String, Object>> events, List<Map<String, Object>> top) {
        this(System.currentTimeMillis(), snapshots, grants, events, top, null);
    }

    GatewayBatch(long capturedAt, Map<String, Map<String, Object>> snapshots, List<Map<String, String>> grants,
                 List<Map<String, Object>> events, List<Map<String, Object>> top, Map<String, Object> staff) {
        this.capturedAt = capturedAt;
        this.snapshots = snapshots;
        this.grants = grants;
        this.events = events;
        this.top = top;
        this.staff = staff;
    }

    GatewayBatch page(List<String> refs) {
        Map<String, Map<String, Object>> selected = new LinkedHashMap<>();
        for (String ref : refs) selected.put(ref, snapshots.get(ref));
        return new GatewayBatch(capturedAt, selected, matching(grants, selected), matching(events, selected), top, staff);
    }

    private static <T> List<Map<String, T>> matching(List<Map<String, T>> items, Map<String, ?> selected) {
        List<Map<String, T>> result = new ArrayList<>();
        for (Map<String, T> item : items) {
            if (selected.containsKey(item.get("ref"))) result.add(item);
        }
        return result;
    }
}
