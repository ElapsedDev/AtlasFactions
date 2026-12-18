package com.massivecraft.factions.modules.coordination;

import lombok.Value;

import java.util.UUID;
import java.util.regex.Pattern;

@Value
public class Alert {

    // The persistence Gson includes static fields unless explicitly marked transient.
    public static final transient int MAX_HISTORY = 500;
    public static final transient int MAX_LENGTH = 256;
    private static final transient Pattern FORMATTING =
            Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}§<>`]|&[0-9a-fk-orx#]", Pattern.CASE_INSENSITIVE);

    public enum Kind {
        ALERT, PANIC, RAID
    }

    Kind kind;
    UUID actor;
    String name;
    String message;
    long timestamp;

    public static boolean validText(String text) {
        return text != null && text.length() <= MAX_LENGTH && !text.trim().isEmpty() && !FORMATTING.matcher(text).find();
    }

    public boolean isValid() {
        if (kind == null || timestamp <= 0 || message == null) return false;
        if (kind == Kind.RAID) return actor == null && name == null && message.isEmpty();
        return actor != null && validText(name) && name.length() <= 64
                && (kind == Kind.PANIC ? message.isEmpty() : validText(message));
    }
}
