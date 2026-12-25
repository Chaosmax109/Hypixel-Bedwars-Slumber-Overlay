package de.slumberoverlay;

import java.util.Locale;

/** Aussehen des OBS-Overlays. Farben sind 0xRRGGBB, die Transparenz geht von 0 (deckend) bis 100 (unsichtbar). */
public record OverlayStyle(int background, int transparency, int text, int number, int session, int total) {

    public String toJson() {
        String bg = String.format(Locale.ROOT, "rgba(%d,%d,%d,%.2f)", background >> 16 & 255, background >> 8 & 255,
                background & 255, (100 - Math.max(0, Math.min(100, transparency))) / 100.0);
        return "{\"bg\":\"" + bg + "\",\"text\":\"" + hex(text) + "\",\"number\":\"" + hex(number)
                + "\",\"session\":\"" + hex(session) + "\",\"total\":\"" + hex(total) + "\"}";
    }

    private static String hex(int rgb) { return String.format(Locale.ROOT, "#%06x", rgb & 0xFFFFFF); }

    /** Antwort fuer die Overlay-Seite. Aendert sich die Version, laedt sich die Seite in OBS selbst neu. */
    public static String response(TicketTracker tracker, OverlayStyle style, AlertQueue alerts, AlertSettings sound, String version) {
        return "{\"version\":\"" + version + "\",\"tickets\":" + tracker.toJson() + ",\"style\":" + style.toJson()
                + ",\"alerts\":" + alerts.toJson() + ",\"sound\":" + sound.toJson() + "}";
    }
}
