package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.Faction;
import lombok.Value;

import java.util.Collections;
import java.util.List;

@Value
public class Application {

    public enum Status {
        PENDING, SHORTLISTED, INVITED, DECLINED, WITHDRAWN, EXPIRED
    }

    String team;
    String tag;
    long submitted;
    long expires;
    List<String> questions;
    List<String> answers;
    Status status;
    String note;

    public static String key(Faction faction) {
        return faction.getId() + ":" + faction.getFoundedDate();
    }

    public String factionId() {
        return factionId(team);
    }

    // Imported faction IDs may contain colons. Only the final separator belongs to the founding date.
    static String factionId(String key) {
        int separator = key.lastIndexOf(':');
        return separator < 0 ? "" : key.substring(0, separator);
    }

    public List<String> getQuestions() {
        return Collections.unmodifiableList(questions);
    }

    public List<String> getAnswers() {
        return Collections.unmodifiableList(answers);
    }

    public Status state(long now) {
        return open() && now >= expires ? Status.EXPIRED : status;
    }

    private boolean open() {
        return status == Status.PENDING || status == Status.SHORTLISTED;
    }

    public boolean pending(long now) {
        return open() && submitted <= now && now < expires;
    }

    Application change(Status next, String comment) {
        return new Application(team, tag, submitted, expires, questions, answers, next, comment);
    }

    boolean valid() {
        if (team == null || factionId().trim().isEmpty()
                || !team.substring(team.lastIndexOf(':') + 1).matches("[0-9]+")
                || tag == null || tag.isEmpty() || tag.length() > 256
                || submitted <= 0 || expires <= submitted || status == null || questions == null || answers == null
                || questions.size() > 4 || questions.size() != answers.size() || note == null
                || (!note.isEmpty() && !Listing.plain(note, 160))) return false;
        for (String question : questions) if (question == null || question.length() > 100) return false;
        for (String answer : answers) if (!Listing.plain(answer, 160)) return false;
        return true;
    }
}
