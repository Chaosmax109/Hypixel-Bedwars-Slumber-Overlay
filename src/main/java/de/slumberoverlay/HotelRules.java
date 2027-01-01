package de.slumberoverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Deutet die Texte aus den Menues und Schildern des Slumber Hotels. */
final class HotelRules {
    enum Sign { NONE, TRADE, QUEST }

    static final String INVENTORY = "Slumber Inventory", COSMETICS = "Slumber Cosmetics", BOONS = "Boon Collection", QUEST_LOG = "Quest Log",
            MINION = "Ender Dust Minion", MINION_OWNER = "SkyBlock Player", MINION_DOOR = "Door from the Sky";
    /** So viele Items kostet ein Tausch gegen 50 Tickets. */
    private static final Map<String, Integer> TRADES = Map.ofEntries(
            Map.entry("Bed Sheet", 20), Map.entry("Diamond Essence", 150), Map.entry("Emerald Essence", 35),
            Map.entry("Ender Dust", 100), Map.entry("Forge Coal", 15), Map.entry("Gold Essence", 400),
            Map.entry("Iron Essence", 4000), Map.entry("Nether Star", 5), Map.entry("Player Soul", 40),
            Map.entry("Potion Bottle", 5), Map.entry("Shop Spice", 550), Map.entry("Void Husk", 30));
    private static final Pattern AMOUNT = Pattern.compile("^You have: ([0-9,]+)");
    private static final Pattern PLAYER_CHAT = Pattern.compile("^(?:(?:Party|Guild|Officer|Co-op|Friend) >|From |To |(?!Quest|Objective).{0,40}?\\w{1,16}(?: \\[[^]]*\\])?: )");
    private static final Pattern QUEST_WORDS = Pattern.compile("(?i)quest|objective|slumber|hotel|obtained|received|unlocked|you (?:found|collected|gave|traded)");
    private static final Pattern COLLECTED = Pattern.compile("^Collected [0-9,]+ .+ from your minion!$");
    private static final Pattern MULTIPLIER = Pattern.compile("^\\+[0-9.,]+% .+");

    private static final Pattern QUEST_NPC = Pattern.compile("(?:Speak|Talk) (?:to|with) (?:the )?((?:(?! to | and |[.!?] ).)+) to continue this quest");

    private HotelRules() {}

    static String strip(String text) { return text.replaceAll("\u00a7.", "").trim(); }

    static boolean isMenu(String title, String menu) { return strip(title).endsWith(menu); }

    /** Reicht die Menge im Slumber Inventory fuer mindestens einen Tausch? */
    static boolean tradable(List<String> tooltip) {
        Integer price = tooltip.isEmpty() ? null : TRADES.get(strip(tooltip.get(0)));
        if (price == null) return false;
        for (String line : tooltip) {
            Matcher m = AMOUNT.matcher(strip(line));
            if (m.find()) return Long.parseLong(m.group(1).replace(",", "")) >= price;
        }
        return false;
    }

    /** Bietet Hostess Katrina den Artikel zum Kauf an und sind alle Bedingungen abgehakt? */
    static boolean purchasable(List<String> tooltip) {
        boolean offered = false;
        for (String raw : tooltip) {
            String line = strip(raw);
            if (line.matches("^[\u2716\u2717\u2718\u2715\u274c].*")) return false;
            if (line.equals("Click to purchase!")) offered = true;
        }
        return offered;
    }

    /** Text wie "+80% Slumber Tickets" aus dem Item "Total Multipliers", sonst null. */
    static String multiplier(List<String> tooltip) {
        if (tooltip.isEmpty() || !strip(tooltip.get(0)).equals("Total Multipliers")) return null;
        List<String> found = new ArrayList<>();
        for (String raw : tooltip) {
            String line = strip(raw);
            if (MULTIPLIER.matcher(line).matches()) found.add(line.replaceAll(" *\\([^)]*\\)$", ""));
        }
        return found.isEmpty() ? null : String.join(", ", found);
    }

    /** Nur Texte vom NPC oder Server zu Quests; Nachrichten anderer Spieler nie. */
    static boolean questChat(String line) {
        String text = strip(line);
        if (text.startsWith("[NPC] ")) return true;
        return !PLAYER_CHAT.matcher(text).find() && QUEST_WORDS.matcher(text).find();
    }

    static String minionStatus(boolean filled) {
        return MINION_OWNER + (filled ? ": Abholbereit! (" + MINION_DOOR + ")" : ": Nichts abzuholen");
    }

    static boolean isMinionMenu(String title) { return strip(title).startsWith(MINION); }

    static boolean minionEmptied(String chatLine) { return COLLECTED.matcher(strip(chatLine)).matches(); }

    /** Liegt im Minion-Menue etwas zum Einsammeln? null, solange das Menue noch laedt. */
    static Boolean minionFilled(List<List<String>> items) {
        boolean loaded = false;
        for (List<String> tooltip : items) {
            if (!tooltip.isEmpty() && strip(tooltip.get(0)).equals("Collect All")) loaded = true;
            for (String line : tooltip) if (strip(line).startsWith("Click \"Collect All\" below")) return true;
        }
        return loaded ? false : null;
    }

    /** Bei wem laufende Quests weitergehen; null, solange das Quest Log noch laedt. */
    static List<String> questNpcs(List<List<String>> items) {
        List<String> npcs = new ArrayList<>();
        boolean loaded = false;
        for (List<String> tooltip : items) {
            if (!tooltip.isEmpty() && strip(tooltip.get(0)).equals("Completed Quests")) loaded = true;
            List<String> lines = tooltip.stream().map(HotelRules::strip).toList();
            Matcher npc = QUEST_NPC.matcher(String.join(" ", lines)); // der Satz ist umgebrochen
            if (lines.contains("IN PROGRESS") && npc.find()) npcs.add(npc.group(1));
        }
        return loaded ? npcs : null;
    }

    static Sign sign(String text) {
        String sign = strip(text);
        if (sign.equals("TRADE AVAILABLE")) return Sign.TRADE;
        return sign.contains("QUEST") && !sign.contains("MASTER") ? Sign.QUEST : Sign.NONE;
    }
}
