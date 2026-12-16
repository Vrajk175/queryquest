package com.queryquest.progress;

/** Level badges (spec 6.4): share of a level's questions solved. */
public enum Badge {
    BRONZE("Bronze", 30),
    SILVER("Silver", 60),
    GOLD("Gold", 100);

    private final String label;
    private final int percent;

    Badge(String label, int percent) {
        this.label = label;
        this.percent = percent;
    }

    public String getLabel() {
        return label;
    }

    public int getPercent() {
        return percent;
    }

    /** Highest badge reached, or null. */
    public static Badge earned(int solved, int total) {
        Badge best = null;
        for (Badge b : values()) {
            if (total > 0 && solved * 100 >= b.percent * total) best = b;
        }
        return best;
    }

    /** Next badge still to reach, or null after Gold. */
    public static Badge next(int solved, int total) {
        for (Badge b : values()) {
            if (total == 0 || solved * 100 < b.percent * total) return b;
        }
        return null;
    }
}
