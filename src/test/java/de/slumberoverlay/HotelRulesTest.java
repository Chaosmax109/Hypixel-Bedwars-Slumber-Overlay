package de.slumberoverlay;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class HotelRulesTest {
    static int checks;
    static void eq(Object want, Object got) {
        if (!java.util.Objects.equals(want, got)) throw new AssertionError("Pruefung " + (checks + 1) + ": erwartet " + want + ", war " + got);
        checks++;
    }

    public static void main(String[] a) throws Exception {
        if (a.length == 2 && a[0].equals("replay")) { replay(Path.of(a[1])); return; }
        eq(true, HotelRules.tradable(item("\u00a7cShop Spice", "\u00a78Resource", "\u00a77You have: \u00a7a1,306\u00a78/100,000")));
        eq(true, HotelRules.tradable(item("\u00a7aPotion Bottle", "\u00a77You have: \u00a7a5\u00a78/100,000")));
        eq(false, HotelRules.tradable(item("\u00a7aPotion Bottle", "\u00a77You have: \u00a7a4\u00a78/100,000")));
        eq(false, HotelRules.tradable(item("\u00a75Void Husk", "\u00a77You have: \u00a7a14\u00a78/100,000")));
        eq(false, HotelRules.tradable(item("\u00a7aAlter Schluessel", "\u00a77You have: \u00a7a999")));
        eq(false, HotelRules.tradable(List.of()));
        eq(true, HotelRules.purchasable(item("\u00a7aLimbo", "\u00a77Requirements:", "\u00a7a\u2714 1,500 Slumber Tickets", "\u00a7eClick to purchase!")));
        eq(false, HotelRules.purchasable(item("\u00a7aLimbo", "\u00a7c\u2716 1,500 Slumber Tickets", "\u00a7eClick to purchase!")));
        eq(false, HotelRules.purchasable(item("\u00a7aLimbo", "\u00a7eClick to select!")));
        eq("+80% Slumber Tickets", HotelRules.multiplier(item("\u00a76Total Multipliers", "\u00a7e+80% Slumber Tickets \u00a78(in-game)")));
        eq("+80% Slumber Tickets, +10% Bed Wars XP", HotelRules.multiplier(item("Total Multipliers", "+80% Slumber Tickets (in-game)", "+10% Bed Wars XP")));
        eq(null, HotelRules.multiplier(item("Oasis Boon", "+50% Slumber Tickets")));
        eq(HotelRules.Sign.TRADE, HotelRules.sign("\u00a7d\u00a7lTRADE AVAILABLE"));
        eq(HotelRules.Sign.QUEST, HotelRules.sign("\u00a7d\u00a7lQUEST AVAILABLE"));
        eq(HotelRules.Sign.NONE, HotelRules.sign("\u00a7d\u00a7lCOSMETICS"));
        eq(HotelRules.Sign.NONE, HotelRules.sign("\u00a7eQuest Master"));
        eq(true, HotelRules.isMenu("(2/3) Slumber Cosmetics", HotelRules.COSMETICS));
        eq(true, HotelRules.minionEmptied("Collected 300 Ender Dust from your minion!"));
        eq(true, HotelRules.minionEmptied("\u00a7aCollected 10 Slumber Tickets from your minion!"));
        eq(false, HotelRules.minionEmptied("[MVP+] Max: Collected 300 Ender Dust from your minion!"));
        List<String> all = item("\u00a7aCollect All", "\u00a7eClick to to collect all items!");
        eq(true, HotelRules.minionFilled(List.of(item("\u00a73Ender Dust", "\u00a77Click \"Collect All\" below to collect"), all)));
        eq(false, HotelRules.minionFilled(List.of(all)));
        eq(null, HotelRules.minionFilled(List.of()));
        eq(true, HotelRules.isMinionMenu("Ender Dust Minion X"));
        eq("SkyBlock Player: Abholbereit! (Door from the Sky)", HotelRules.minionStatus(true));
        eq("SkyBlock Player: Nichts abzuholen", HotelRules.minionStatus(false));
        eq(HotelRules.MINION_DOOR, HotelRules.strip("\u00a7aDoor from the Sky"));
        eq(true, HotelRules.questChat("\u00a7e[NPC] Wally: Hello!"));
        eq(true, HotelRules.questChat("Quest Complete: The Door"));
        eq(true, HotelRules.questChat("You unlocked a new Quest!"));
        eq(false, HotelRules.questChat("[MVP+] Max: which quest?"));
        eq(false, HotelRules.questChat("Max [TAG]: which quest?"));
        eq(false, HotelRules.questChat("Party > [VIP] Max: quest hotel"));
        eq(false, HotelRules.questChat("From [VIP] Max: quest"));
        List<String> done = item("\u00a7aCompleted Quests"), quest = item("\u00a7eAppetizers", "\u00a78Slumber Quest", "\u00a7fSpeak with \u00a75Trance\u00a7f and learn how to",
                "\u00a7fbake your first \u00a76Feastfood\u00a7f.", "\u00a77Speak to Trance to continue this", "\u00a77quest.", "\u00a7e\u00a7lIN PROGRESS", "\u00a7eClick to teleport!");
        eq(List.of("Trance"), HotelRules.questNpcs(List.of(quest, done)));
        eq(null, HotelRules.questNpcs(List.of(quest)));
        eq(List.of(), HotelRules.questNpcs(List.of(item("\u00a7c???", "\u00a78Quest", "\u00a77In their room on the third floor!"), done)));
        eq(List.of("Hotel Receptionist"), HotelRules.questNpcs(List.of(item("X", "Speak to the Hotel Receptionist to", "continue this quest.", "IN PROGRESS"), done)));
        System.out.println(checks + " Hotel-Pruefungen OK");
    }

    private static List<String> item(String... lines) { return List.of(lines); }

    /** Wendet die Regeln auf eine Aufnahme aus /slumber aufnahme an. */
    private static void replay(Path file) throws Exception {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        String title = "";
        List<String> tip = new ArrayList<>();
        List<String> lines = new ArrayList<>(Files.readAllLines(file));
        lines.add("== ENDE");
        for (String l : lines) {
            if (l.startsWith("    ")) { tip.add(l.substring(4)); continue; }
            if (!tip.isEmpty()) {
                if (HotelRules.isMenu(title, HotelRules.INVENTORY) && HotelRules.tradable(tip)) out.add("TAUSCH " + HotelRules.strip(tip.get(0)));
                if (HotelRules.isMenu(title, HotelRules.COSMETICS) && HotelRules.purchasable(tip)) out.add("KAUF " + HotelRules.strip(tip.get(0)));
                if (HotelRules.isMenu(title, HotelRules.BOONS) && HotelRules.multiplier(tip) != null) out.add("BOON " + HotelRules.multiplier(tip));
                tip.clear();
            }
            if (l.startsWith("== MENUE ")) title = l.substring(9);
            if (l.startsWith("NPC ")) { String[] p = l.split(" \\| "); if (HotelRules.sign(p[1]) != HotelRules.Sign.NONE) out.add(HotelRules.sign(p[1]) + " " + p[2]); }
        }
        out.forEach(System.out::println);
    }
}
