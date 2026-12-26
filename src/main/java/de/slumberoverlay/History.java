package de.slumberoverlay;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.TreeMap;

/** Verdiente Tickets pro Tag. Ausgaben zaehlen nicht. */
public class History {
    public static final int MAX_DAYS = 7;
    private static final int KEEP_DAYS = 90;

    public record Day(LocalDate date, long earned) {
        public String label() { return date.getDayOfWeek().getDisplayName(TextStyle.SHORT_STANDALONE, Locale.GERMAN).replace(".", ""); }
    }

    private final TreeMap<LocalDate, Long> earned = new TreeMap<>();

    public synchronized void add(LocalDate date, long amount) {
        if (amount > 0) earned.merge(date, amount, Long::sum);
        earned.headMap(earned.isEmpty() ? date : earned.lastKey().minusDays(KEEP_DAYS)).clear();
    }

    /** Die letzten Tage bis heute, auch Tage ohne Tickets. */
    public synchronized List<Day> lastDays(LocalDate today, int count) {
        List<Day> days = new ArrayList<>();
        for (int i = Math.clamp(count, 1, MAX_DAYS) - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            days.add(new Day(date, earned.getOrDefault(date, 0L)));
        }
        return days;
    }

    public static String title(int count) { return count == 1 ? "Heute" : count + " Tage"; }

    public String toJson(LocalDate today, int count) {
        StringBuilder json = new StringBuilder("[");
        for (Day day : lastDays(today, count)) {
            if (json.length() > 1) json.append(',');
            json.append("{\"date\":\"").append(day.date()).append("\",\"label\":\"").append(day.label())
                    .append("\",\"earned\":").append(day.earned()).append('}');
        }
        return json.append(']').toString();
    }

    public synchronized void load(File file) throws IOException {
        Properties p = Store.read(file);
        for (String key : p.stringPropertyNames()) {
            try {
                earned.put(LocalDate.parse(key), Long.parseLong(p.getProperty(key).trim()));
            } catch (DateTimeParseException | NumberFormatException ignored) {
                // Unlesbare Zeile: nur dieser Tag fehlt
            }
        }
    }

    public synchronized void save(File file) throws IOException {
        Properties p = new Properties();
        earned.forEach((date, amount) -> p.setProperty(date.toString(), amount.toString()));
        Store.write(file, p);
    }
}
