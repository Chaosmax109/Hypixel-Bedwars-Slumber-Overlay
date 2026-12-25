package de.slumberoverlay;

import java.util.Locale;

public record AlertSettings(int volume, AlertSound session, AlertSound total) {
    public String toJson() {
        return "{\"volume\":" + volume + ",\"session\":\"" + session.name().toLowerCase(Locale.ROOT)
                + "\",\"total\":\"" + total.name().toLowerCase(Locale.ROOT) + "\"}";
    }
}
