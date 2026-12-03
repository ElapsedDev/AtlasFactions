package com.massivecraft.factions.message;

public class Refactor {

    private final String placeholder;
    private final String replace;

    public Refactor(String Placeholder, String replace) {
        this.placeholder = Placeholder;
        this.replace = replace;
    }

    public Refactor(String Placeholder, boolean bool) {
        this.replace = String.valueOf(bool);
        this.placeholder = Placeholder;
    }

    public Refactor(String Placeholder, int i) {
        this.replace = String.valueOf(i);
        this.placeholder = Placeholder;
    }

    public Refactor(String Placeholder, double i) {
        this.replace = String.valueOf(i);
        this.placeholder = Placeholder;
    }

    public Refactor(String Placeholder, long i) {
        this.replace = String.valueOf(i);
        this.placeholder = Placeholder;
    }

    public Refactor(String Placeholder, float i) {
        this.replace = String.valueOf(i);
        this.placeholder = Placeholder;
    }


    public String getReplace() {
        return this.replace;
    }

    public String getPlaceholder() {
        return this.placeholder;
    }


}
