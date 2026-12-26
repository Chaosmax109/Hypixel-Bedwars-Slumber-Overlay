package de.slumberoverlay;

import java.util.List;
import java.util.Locale;

/** Tab-Vorschlaege fuer /slumber. Das letzte Argument ist das Wort, das gerade getippt wird (evtl. leer). */
public final class Completions {
    private Completions() {}

    public static List<String> complete(String[] args) {
        if (args.length == 0) return List.of();
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options(args).stream().filter(option -> option.startsWith(typed)).toList();
    }

    private static List<String> options(String[] args) {
        String sub = args[0].toLowerCase(Locale.ROOT);
        boolean goal = sub.equals("goal") || sub.equals("ziel");
        if (args.length == 1) return List.of("sync", "goal", "alert", "set", "reset", "verlauf", "aufnahme", "debug");
        if (args.length == 2 && goal) return List.of("session", "gesamt", "bis");
        if (args.length == 2 && sub.equals("alert")) return List.of("session", "gesamt");
        if (args.length == 3 && goal) {
            if (args[1].equalsIgnoreCase("bis")) return List.of("30k", "50k", "75k", "100k");
            return args[1].equalsIgnoreCase("session")
                    ? List.of("500", "1000", "2500", "aus")
                    : List.of("25k", "50k", "100k", "aus");
        }
        return List.of();
    }
}
