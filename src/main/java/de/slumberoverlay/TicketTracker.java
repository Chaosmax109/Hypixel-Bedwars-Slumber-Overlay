package de.slumberoverlay;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zaehlt Slumber Tickets. Enthaelt absichtlich keinen Minecraft-Code, damit es testbar bleibt. */
public class TicketTracker {
    private static final String NUM = "(\\d[\\d,.]*)";
    private static final Pattern GAIN = Pattern.compile("^\\+" + NUM + " Slumber Tickets?!?(?: \\(.+\\).*)?$");
    private static final Pattern TRADE = Pattern.compile("^You traded .+ for " + NUM + " Slumber Tickets?!$");
    private static final Pattern MINION = Pattern.compile("^Collected " + NUM + " Slumber Tickets? from your minion!$");
    private static final Pattern CAPACITY = Pattern.compile("^You can now hold up to " + NUM + " Slumber Tickets?!$");

    private static final Pattern LABEL_FIRST =
            Pattern.compile("Tickets?:\\s*" + NUM + "(?:\\s*/\\s*" + NUM + ")?$");
    private static final Pattern NUMBER_FIRST =
            Pattern.compile("^" + NUM + "(?:\\s*/\\s*" + NUM + ")?\\s*(?:Slumber )?Tickets?$");

    private long total = -1;
    private long capacity = -1;
    private long session = 0;
    private long sessionGoal = 0; // 0 = kein Ziel
    private long totalGoal = 0;
    private long balanceTarget = 0; // Wunschstand des Rechners, 0 = keiner
    private long calculatedGoal = 0; // daraus berechnetes Session-Ziel
    private String lastObservation = "";

    /** @return true, wenn sich etwas geaendert hat */
    public synchronized boolean onChat(String raw) {
        String line = clean(raw);
        Matcher m = CAPACITY.matcher(line);
        if (m.matches()) {
            capacity = number(m.group(1));
            return true;
        }
        for (Pattern p : new Pattern[]{GAIN, TRADE, MINION}) {
            m = p.matcher(line);
            if (m.matches()) {
                long amount = number(m.group(1));
                if (amount <= 0) return false;
                session += amount;
                if (total >= 0) {
                    total += amount;
                    if (capacity > 0 && total > capacity) total = capacity;
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Echter Kontostand aus Scoreboard oder Wallet-Item. Derselbe Text wird nur einmal uebernommen,
     * damit eine noch nicht aktualisierte Anzeige keinen neueren Chat-Gewinn ueberschreibt.
     */
    public synchronized boolean onObserved(List<String> lines) {
        for (String raw : lines) {
            String line = clean(raw);
            Matcher m = LABEL_FIRST.matcher(line);
            if (!m.find()) {
                m = NUMBER_FIRST.matcher(line);
                if (!m.matches()) continue;
            }
            if (line.equals(lastObservation)) return false;
            lastObservation = line;
            total = number(m.group(1));
            if (m.group(2) != null) capacity = number(m.group(2));
            return true;
        }
        return false;
    }

    public synchronized void forgetObservation() { lastObservation = ""; }
    public synchronized void setTotal(long value) { total = value; }
    public synchronized void setCapacity(long value) { capacity = value; }
    public synchronized void resetSession() { session = 0; }
    public synchronized long getTotal() { return total; }
    public synchronized long getCapacity() { return capacity; }
    public synchronized long getSession() { return session; }

    public synchronized void setGoals(long session, long total) {
        sessionGoal = session;
        totalGoal = total;
    }
    public synchronized long getSessionGoal() { return sessionGoal; }
    public synchronized long getTotalGoal() { return totalGoal; }

    public synchronized void setBalanceTarget(long target, long goal) {
        balanceTarget = target;
        calculatedGoal = goal;
    }
    public synchronized long getBalanceTarget() { return balanceTarget; }
    public synchronized long getCalculatedGoal() { return calculatedGoal; }

    public synchronized String toJson() {
        return "{\"total\":" + total + ",\"capacity\":" + capacity + ",\"session\":" + session
                + ",\"sessionGoal\":" + sessionGoal + ",\"totalGoal\":" + totalGoal + "}";
    }

    /** Entfernt Farbcodes und die unsichtbaren Zeichen, die Hypixel ins Scoreboard einbaut. */
    public static String clean(String s) {
        return s.replaceAll("\u00a7.", "").replaceAll("[^\\x20-\\x7E]", "").trim();
    }

    private static long number(String s) {
        return Long.parseLong(s.replaceAll("[,.]", ""));
    }
}
