package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.modules.recruitment.Application.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Keep one authoritative copy of each application, including decisions made while offline. */
public final class Candidate {

    private Listing profile = new Listing();
    private List<Application> history = new ArrayList<>();

    public Listing profile() {
        return profile;
    }

    public synchronized List<Application> history() {
        return new ArrayList<>(history);
    }

    public synchronized Candidate copy() {
        Candidate copy = new Candidate();
        copy.profile = profile.copy();
        copy.history.addAll(history);
        return copy;
    }

    public synchronized boolean empty() {
        return history.isEmpty() && profile.empty();
    }

    public synchronized Application pending(String key, long now) {
        for (Application entry : history) {
            if (entry.getTeam().equals(key) && entry.pending(now)) return entry;
        }
        return null;
    }

    public synchronized boolean submit(Faction team, RecruitmentSettings rules, List<String> answers, long now) {
        if (!rules.applicationsEnabled() || profile.isBlocked() || answers.size() != rules.getQuestions().size()
                || (!history.isEmpty() && now - history.get(0).getSubmitted() < rules.getApplyCooldown() * 1000L)) {
            return false;
        }
        for (String answer : answers) if (!Listing.plain(answer, rules.getTextLimit())) return false;
        String key = Application.key(team);
        int count = 0;
        for (Application entry : history) {
            if (!entry.pending(now)) continue;
            if (entry.getTeam().equals(key) || ++count >= rules.getMaxPending()) return false;
        }
        // Imported faction metadata must pass the same checks as a saved application before we evict history.
        Application application = new Application(key, team.getTag(), now,
                now + TimeUnit.HOURS.toMillis(rules.getApplicationHours()), new ArrayList<>(rules.getQuestions()),
                new ArrayList<>(answers), Status.PENDING, "");
        if (!application.valid()) return false;

        for (int i = history.size() - 1; i >= 0 && history.size() >= rules.getHistoryLimit(); i--) {
            if (!history.get(i).pending(now)) history.remove(i);
        }
        history.add(0, application);
        return true;
    }

    public synchronized boolean review(Application selected, Status status, String note, long now) {
        if (selected == null || !selected.pending(now)) return false;
        for (int i = 0; i < history.size(); i++) {
            if (history.get(i) != selected) continue;
            history.set(i, selected.change(status, note));
            return true;
        }
        return false;
    }

    public synchronized void withdrawAll() {
        profile.withdraw();
        withdraw(null);
    }

    synchronized void withdraw(String team) {
        long now = GameTime.millis();
        for (int i = 0; i < history.size(); i++) {
            Application entry = history.get(i);
            if (team != null && !team.equals(entry.getTeam())) continue;
            if (entry.getStatus() == Status.PENDING || entry.getStatus() == Status.SHORTLISTED) {
                Status result = entry.state(now) == Status.EXPIRED ? Status.EXPIRED : Status.WITHDRAWN;
                history.set(i, entry.change(result, entry.getNote()));
            }
        }
    }

    public boolean valid() {
        if (profile == null || !profile.valid() || history == null || history.size() > 50) return false;
        for (Application entry : history) if (entry == null || !entry.valid()) return false;
        return true;
    }
}
