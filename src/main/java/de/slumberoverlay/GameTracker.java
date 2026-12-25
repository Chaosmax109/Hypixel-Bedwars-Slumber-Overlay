package de.slumberoverlay;

import java.util.regex.Pattern;

/** Zaehlt Bed-Wars-Runden der laufenden Session anhand der Chat-Meldungen. */
public class GameTracker {
    private static final Pattern START = Pattern.compile("^Protect your bed and destroy the enemy beds\\.$");
    private static final Pattern END = Pattern.compile("^1st Killer - .+$");
    private static final Pattern OWN_OUT = Pattern.compile("^You have been eliminated!$");
    private static final Pattern TEAM_OUT = Pattern.compile("^TEAM ELIMINATED > .+$");
    private static final Pattern TICKET_WIN = Pattern.compile("^\\+[\\d,.]+ Slumber Tickets?!? .*\\(Win\\).*$");
    /** Bei vollem Wallet fehlt die Ticket-Zeile. Tokens gibt es aber auch in anderen Spielmodi. */
    private static final Pattern TOKEN_WIN = Pattern.compile("^\\+[\\d,.]+ tokens?!? .*\\(Win\\).*$");

    private enum Result { NONE, OPEN, LOST, WON }

    private int played, won, lost;
    private Result current = Result.NONE;
    private boolean left;         // Welt seit Rundenstart gewechselt
    private boolean eliminated;   // selbst raus, Team evtl. noch im Spiel
    private boolean justEliminated;

    public synchronized void onChat(String raw) {
        String line = TicketTracker.clean(raw);
        if (line.isEmpty()) return;
        boolean previousWasOwnOut = justEliminated;
        justEliminated = false;
        if (START.matcher(line).matches()) {
            lose(); // vorige Runde ohne Ergebnis verlassen
            current = Result.OPEN;
            left = eliminated = false;
            played++;
        } else if (current == Result.NONE) {
            return;
        } else if (OWN_OUT.matcher(line).matches()) {
            eliminated = justEliminated = true;
        } else if (TEAM_OUT.matcher(line).matches()) {
            if (previousWasOwnOut) lose(); // direkt danach ist immer das eigene Team gemeint
        } else if (END.matcher(line).matches()) {
            if (!left) lose(); // ein Sieg folgt unmittelbar und korrigiert das
        } else if (TICKET_WIN.matcher(line).matches() || (!left && TOKEN_WIN.matcher(line).matches())) {
            win();
        }
    }

    /** Wer nach dem Ausscheiden geht, hat verloren. Wer lebend geht, kann noch zurueckkommen. */
    public synchronized void onWorldChange() {
        left = true;
        if (eliminated) lose();
    }

    private void lose() {
        if (current != Result.OPEN) return;
        current = Result.LOST;
        lost++;
    }

    private void win() {
        if (current == Result.WON) return;
        if (current == Result.LOST) lost--;
        current = Result.WON;
        won++;
    }

    /** Eine noch laufende Runde gehoert zur neuen Session. */
    public synchronized void reset() {
        if (current != Result.OPEN) current = Result.NONE;
        played = current == Result.OPEN ? 1 : 0;
        won = lost = 0;
    }

    public synchronized int getPlayed() { return played; }
    public synchronized int getWon() { return won; }
    public synchronized int getLost() { return lost; }
}
