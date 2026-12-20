package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.config.settings.RecruitmentSettings;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** A draft is private. Editing a live listing withdraws it until the owner publishes again. */
@Getter
public final class Listing {

    private List<String> roles = new ArrayList<>();
    private String region = "";
    private String schedule = "";
    private String experience = "";
    private String zone = "";
    private String about = "";
    private boolean statistics;
    private int kills;
    private int deaths;
    private long published;
    private long expires;
    private boolean blocked;

    public synchronized List<String> getRoles() {
        return Collections.unmodifiableList(new ArrayList<>(roles));
    }

    public synchronized Listing copy() {
        Listing copy = new Listing();
        copy.roles.addAll(roles);
        copy.region = region;
        copy.schedule = schedule;
        copy.experience = experience;
        copy.zone = zone;
        copy.about = about;
        copy.statistics = statistics;
        copy.kills = kills;
        copy.deaths = deaths;
        copy.published = published;
        copy.expires = expires;
        copy.blocked = blocked;
        return copy;
    }

    public synchronized boolean isBlocked() {
        return blocked;
    }

    public synchronized boolean visible(long now) {
        return !blocked && published > 0 && published <= now && now < expires;
    }

    public synchronized boolean empty() {
        return !blocked && published == 0 && !statistics && roles.isEmpty() && about.isEmpty()
                && region.isEmpty() && schedule.isEmpty() && experience.isEmpty() && zone.isEmpty();
    }

    public synchronized void moderate(boolean block) {
        blocked = block;
        if (block) expires = 0;
    }

    public synchronized void withdraw() {
        expires = 0;
    }

    public synchronized boolean publish(RecruitmentSettings rules, long now, int kills, int deaths) {
        if (blocked || visible(now) || (published > 0 && now - published < rules.getPublishCooldown() * 1000L)) {
            return false;
        }
        // A draft may predate the current choices and text limit.
        if (roles.isEmpty() || !rules.getRoles().containsAll(roles) || about.length() > rules.getTextLimit()
                || !configured(region, rules.getRegions()) || !configured(zone, rules.getTimeZones())
                || !configured(schedule, rules.getSchedules()) || !configured(experience, rules.getExperience())) {
            return false;
        }
        this.kills = statistics && rules.isStatistics() ? Math.max(0, kills) : 0;
        this.deaths = statistics && rules.isStatistics() ? Math.max(0, deaths) : 0;
        published = now;
        expires = now + TimeUnit.HOURS.toMillis(rules.getListingHours());
        return true;
    }

    public synchronized boolean edit(RecruitmentSettings rules, String field, String value) {
        if (blocked || value.isEmpty()) return false;
        boolean clear = value.equals("-");
        switch (field) {
            case "role":
                if (clear) roles.clear();
                else {
                    String role = choice(rules.getRoles(), value);
                    if (role == null) return false;
                    if (!roles.remove(role)) {
                        if (roles.size() >= 8) return false;
                        roles.add(role);
                    }
                }
                break;
            case "about":
                if (!plain(value, rules.getTextLimit())) return false;
                about = clear ? "" : value;
                break;
            case "stats":
                if (!rules.isStatistics() || !("on".equals(value) || "off".equals(value))) return false;
                statistics = "on".equals(value);
                kills = deaths = 0;
                break;
            default:
                String option = clear ? "" : choice(options(rules, field), value);
                if (option == null) return false;
                switch (field) {
                    case "region": region = option; break;
                    case "schedule": schedule = option; break;
                    case "experience": experience = option; break;
                    case "zone": zone = option; break;
                    default: return false;
                }
        }
        withdraw();
        return true;
    }

    public static List<String> options(RecruitmentSettings rules, String field) {
        switch (field) {
            case "role": return rules.getRoles();
            case "region": return rules.getRegions();
            case "schedule": return rules.getSchedules();
            case "experience": return rules.getExperience();
            case "zone": return rules.getTimeZones();
            default: return Collections.emptyList();
        }
    }

    private static boolean configured(String value, List<String> choices) {
        return value.isEmpty() || choices.contains(value);
    }

    private static String choice(List<String> choices, String value) {
        for (String item : choices) if (item.equalsIgnoreCase(value)) return item;
        return null;
    }

    public synchronized boolean matches(String filter, String value) {
        switch (filter) {
            case "role": return choice(roles, value) != null;
            case "region": return region.equalsIgnoreCase(value);
            case "schedule": return schedule.equalsIgnoreCase(value);
            case "experience": return experience.equalsIgnoreCase(value);
            case "zone": return zone.equalsIgnoreCase(value);
            default: return filter.isEmpty();
        }
    }

    public static boolean plain(String value, int max) {
        return value != null && value.length() <= max && !value.trim().isEmpty()
                && value.matches("[\\p{L}\\p{N} .,'!?():_+/-]+");
    }

    public boolean valid() {
        if (roles == null || roles.size() > 8 || published < 0 || expires < 0
                || (expires != 0 && (published == 0 || expires <= published || roles.isEmpty() || blocked))
                || kills < 0 || deaths < 0) return false;
        for (String role : roles) if (!plain(role, 32)) return false;
        for (String field : new String[] {region, schedule, experience, zone}) {
            if (field == null || (!field.isEmpty() && !plain(field, 32))) return false;
        }
        return about != null && (about.isEmpty() || plain(about, 160));
    }
}
