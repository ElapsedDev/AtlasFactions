package com.massivecraft.factions.modules.duties;

import lombok.Value;

import java.util.concurrent.TimeUnit;

@Value
public class Duty {

    public enum Kind { MANUAL, WALLS, BUFFERS, MISSIONS, EVENT }
    public enum Priority { HIGH, NORMAL, LOW }
    public enum State { SCHEDULED, OPEN, REVIEW, DONE, MISSED }

    long id;
    String member;
    String group;
    Kind kind;
    Priority priority;
    String title;
    long start;
    long due;
    int goal;
    int progress;
    long submitted;
    long completed;

    public State state(long now) {
        if (completed != 0) return State.DONE;
        // A timely submission stays reviewable even if the officer returns after its deadline.
        if (submitted != 0) return State.REVIEW;
        if (now >= due) return State.MISSED;
        return now < start ? State.SCHEDULED : State.OPEN;
    }

    public boolean closed(long now) {
        return completed != 0 || (submitted == 0 && now >= due);
    }

    Duty advance(int amount, long now) {
        int value = progress + Math.min(goal - progress, amount);
        return new Duty(id, member, group, kind, priority, title, start, due, goal, value, submitted,
                value == goal ? now : 0);
    }

    Duty submit(long time) {
        return new Duty(id, member, group, kind, priority, title, start, due, goal, progress, time, 0);
    }

    public static boolean validTitle(String text) {
        return text != null && !text.trim().isEmpty() && text.matches("[\\p{L}\\p{N} .,'!?():_+/-]{1,64}");
    }

    boolean valid() {
        if (id <= 0 || !DutyBoard.validMember(member) || group == null || (!group.isEmpty() && !DutyBoard.validGroup(group))
                || kind == null || priority == null || !validTitle(title) || start <= 0 || due <= start
                || due - start > TimeUnit.DAYS.toMillis(30) || goal < 1 || goal > 100000
                || progress < 0 || progress > goal || (completed != 0) != (progress == goal)) return false;
        if (kind == Kind.MANUAL) {
            return goal == 1 && (submitted == 0 ? completed == 0
                    : submitted >= start && submitted < due && (completed == 0 || completed >= submitted));
        }
        return submitted == 0 && (kind != Kind.EVENT || goal == 1)
                && (completed == 0 || completed >= start && completed < due);
    }
}
