package de.slumberoverlay;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.stream.Collectors;

/** Die letzten Alerts fuer OBS. Die Seite merkt sich die hoechste id und spielt nur neuere ab. */
public class AlertQueue {
    private static final int KEEP = 5;
    private final Deque<String> alerts = new ArrayDeque<>();
    private long lastId;

    public synchronized void push(boolean session, long goal) {
        // Uhrzeit als id, damit sie auch nach einem Neustart des Spiels weiter steigt
        lastId = Math.max(System.currentTimeMillis(), lastId + 1);
        alerts.add("{\"id\":" + lastId + ",\"type\":\"" + (session ? "session" : "total") + "\",\"goal\":" + goal + "}");
        if (alerts.size() > KEEP) alerts.remove();
    }

    public synchronized String toJson() {
        return alerts.stream().collect(Collectors.joining(",", "[", "]"));
    }
}
