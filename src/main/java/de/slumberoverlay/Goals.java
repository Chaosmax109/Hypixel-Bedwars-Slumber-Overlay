package de.slumberoverlay;

import java.util.Locale;

/** Ziel-Eingaben lesen, Fortschritt formatieren und erkennen, wann ein Ziel neu erreicht wurde. */
public final class Goals {
    private Goals() {}

    /** Versteht 5000, 5.000, 5,000 und 5k. Leer oder "off" bedeutet kein Ziel (0), Unlesbares ergibt -1. */
    public static long parse(String input) {
        String s = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || s.equals("off") || s.equals("aus")) return 0;
        long factor = 1;
        if (s.matches("\\d{1,6}k")) {
            factor = 1000;
            s = s.substring(0, s.length() - 1);
        } else if (s.matches("\\d{1,3}([.,]\\d{3})+")) {
            s = s.replaceAll("[.,]", "");
        }
        return s.matches("\\d{1,9}") ? Long.parseLong(s) * factor : -1;
    }

    /**
     * Session-Ziel, mit dem der Kontostand genau target erreicht. Schon Verdientes zaehlt mit,
     * weil der Session-Fortschritt nicht bei 0 anfaengt.
     */
    public static long sessionGoalFor(long target, long total, long session) { return session + target - total; }

    /**
     * Neues Session-Ziel zum gemerkten Wunschstand. 0, wenn der Stand schon vor der Session erreicht war,
     * -1, wenn der Kontostand unbekannt ist.
     */
    public static long recalculate(long target, long total, long session) {
        return total < 0 ? -1 : Math.max(0, sessionGoalFor(target, total, session));
    }

    public static int percent(long value, long goal) {
        return goal <= 0 ? 0 : (int) Math.max(0, Math.min(100, value * 100 / goal));
    }

    public static String format(long n) { return String.format(Locale.GERMANY, "%,d", n); }

    /** Meldet jedes Ziel einmal. Ein Ziel, das beim Setzen schon erreicht ist, meldet nichts. */
    public static final class Watcher {
        private long goal;
        private boolean reached;

        public boolean check(long value, long currentGoal) {
            if (value < 0) return false; // Kontostand noch unbekannt
            boolean now = currentGoal > 0 && value >= currentGoal;
            boolean fresh = now && !reached && currentGoal == goal;
            // Beim Gesamtziel nicht nach jedem Ausgeben erneut melden
            reached = currentGoal == goal ? reached || now : now;
            goal = currentGoal;
            return fresh;
        }

        public void reset() { reached = false; }
    }
}
