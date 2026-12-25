package de.slumberoverlay;

/** Wie voll das Wallet ist. */
public enum LimitLevel {
    NORMAL, WARNING, FULL;

    public static LimitLevel of(long total, long capacity, int warnPercent) {
        if (total < 0 || capacity <= 0) return NORMAL;
        if (total >= capacity) return FULL;
        return total * 100 >= capacity * warnPercent ? WARNING : NORMAL;
    }
}
