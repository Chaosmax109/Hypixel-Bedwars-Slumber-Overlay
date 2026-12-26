package de.slumberoverlay;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Scanner;

public class TrackerTest {
    static int checks;
    static void eq(Object want, Object got) {
        checks++;
        if (!want.equals(got)) throw new AssertionError("erwartet " + want + ", war " + got);
    }
    static String get(int port, String path) throws IOException {
        try (Scanner s = new Scanner(new URL("http://127.0.0.1:" + port + path).openStream(), "UTF-8")) {
            return s.useDelimiter("\\A").next();
        }
    }
    static String demoHistory() {
        History h = new History(); java.time.LocalDate d = java.time.LocalDate.of(2026, 12, 26);
        long[] v = {439, 511, 0, 2381, 442, 1310, 958};
        for (int i = 0; i < 7; i++) h.add(d.minusDays(6 - i), v[i]);
        return h.toJson(d, Integer.getInteger("days", 7));
    }

    public static void main(String[] a) throws Exception {
        TicketTracker t = new TicketTracker();
        // Unbekannter Kontostand: nur die Session zaehlt
        t.onChat("+2 Slumber Tickets (Kill)");
        eq(-1L, t.getTotal()); eq(2L, t.getSession());
        t.setTotal(1000);
        t.onChat("+9 Slumber Tickets (Final Kill)");          eq(1009L, t.getTotal());
        t.onChat("\u00a7e+5 \u00a7eSlumber Tickets (Final Kill)"); eq(1014L, t.getTotal());
        t.onChat("+150 Slumber Tickets");                     eq(1164L, t.getTotal());
        t.onChat("You traded 8,000 Iron Essence for 100 Slumber Tickets!"); eq(1264L, t.getTotal());
        t.onChat("Collected 10 Slumber Tickets from your minion!"); eq(1274L, t.getTotal());
        // Darf nicht zaehlen
        eq(false, t.onChat("\u00a7c+0 Slumber Tickets! (Full) \u00a7l\u00a7e[Toggle Warning]"));
        eq(false, t.onChat("[MVP+] Someone: +500 Slumber Tickets (Win)"));
        eq(false, t.onChat("       You can now trade Nether Stars for Slumber Tickets!"));
        eq(false, t.onChat("+15 Bed Wars XP (Bed Break)"));
        eq(1274L, t.getTotal());
        // Limit
        t.onChat("You can now hold up to 1,300 Slumber Tickets!"); eq(1300L, t.getCapacity());
        t.onChat("+36 Slumber Tickets (Win)"); eq(1300L, t.getTotal());
        // Abgleich; eine veraltete Anzeige ueberschreibt nichts
        eq(true, t.onObserved(Arrays.asList("\u00a7e\u00a7lBED WARS", "\u00a7fSlumber Tickets: \u00a7a7\ud83c\udf6d50\u00a77/\u00a7a10,000")));
        eq(750L, t.getTotal()); eq(10000L, t.getCapacity());
        t.onChat("+18 Slumber Tickets (Bed Destroyed)");
        eq(false, t.onObserved(Arrays.asList("Slumber Tickets: 750/10,000"))); eq(768L, t.getTotal());
        eq(true, t.onObserved(Arrays.asList("768/10,000 Slumber Tickets")));
        eq(false, t.onObserved(Arrays.asList("Cost: 500 Slumber Tickets", "Holds up to 10,000 Slumber Tickets")));
        long sessionBefore = t.getSession();
        t.setTotal(100000);
        eq(false, t.onObserved(Arrays.asList("768/10,000 Slumber Tickets"))); eq(100000L, t.getTotal());
        t.forgetObservation();
        eq(true, t.onObserved(Arrays.asList("768/10,000 Slumber Tickets"))); eq(768L, t.getTotal()); eq(sessionBefore, t.getSession());
        eq(false, t.onChat("\u00a77You earned \u00a7680 \u00a7eSlumber Tickets"));
        // Rechner: 27.576 auf 30.000, ohne und mit schon verdienten Tickets
        eq(2424L, Goals.sessionGoalFor(Goals.parse("30k"), 27576, 0));
        TicketTracker calc = new TicketTracker(); calc.setTotal(27476);
        calc.onChat("+100 Slumber Tickets");
        long calcGoal = Goals.sessionGoalFor(30000, calc.getTotal(), calc.getSession()); eq(2524L, calcGoal);
        calc.onChat("+2,424 Slumber Tickets"); eq(30000L, calc.getTotal()); eq(calcGoal, calc.getSession());
        // Neu rechnen: Ausgabe von 1000, neue Session, schon erreicht, unbekannt; Verdienen aendert nichts
        eq(3524L, Goals.recalculate(30000, 26576, 100)); eq(2424L, Goals.recalculate(30000, 27576, 0));
        eq(2524L, Goals.recalculate(30000, 28576, 1100)); eq(0L, Goals.recalculate(30000, 31000, 0)); eq(-1L, Goals.recalculate(30000, -1, 0));
        // Tab-Vervollstaendigung
        eq(Arrays.asList("bis"), Completions.complete(new String[]{"goal", "b"}));
        eq(Arrays.asList("30k"), Completions.complete(new String[]{"goal", "bis", "3"}));
        eq(8, Completions.complete(new String[]{""}).size());
        eq(Arrays.asList("sync", "set"), Completions.complete(new String[]{"S"}));
        eq(Arrays.asList("session", "gesamt", "bis"), Completions.complete(new String[]{"goal", ""}));
        eq(Arrays.asList("gesamt"), Completions.complete(new String[]{"alert", "g"}));
        eq(Arrays.asList("50k"), Completions.complete(new String[]{"goal", "gesamt", "5"}));
        eq(Arrays.asList("aus"), Completions.complete(new String[]{"goal", "session", "a"}));
        eq(0, Completions.complete(new String[]{"set", ""}).size()); eq(0, Completions.complete(new String[]{"goal", "session", "500", ""}).size());
        eq(0, Completions.complete(new String[]{"xyz"}).size());
        // Speichern und Laden
        File dir = Files.createTempDirectory("slumber").toFile();
        Store s = new Store(dir, "Test_1"); s.save(t);
        TicketTracker loaded = new TicketTracker(); new Store(dir, "Test_1").load(loaded);
        eq(768L, loaded.getTotal()); eq(8977, s.loadPort());
        // Ziele
        eq(5000L, Goals.parse("5.000")); eq(5000L, Goals.parse(" 5k ")); eq(5000L, Goals.parse("5000"));
        eq(0L, Goals.parse("")); eq(0L, Goals.parse("aus")); eq(-1L, Goals.parse("abc")); eq(-1L, Goals.parse("5.00"));
        eq(50, Goals.percent(250, 500)); eq(180, Goals.percent(900, 500)); eq(103, Goals.percent(516, 500)); eq(99, Goals.percent(499, 500)); eq(0, Goals.percent(-1, 500)); eq(0, Goals.percent(5, 0));
        Goals.Watcher w = new Goals.Watcher();
        eq(false, w.check(-1, 100)); eq(false, w.check(0, 100)); eq(false, w.check(99, 100));
        eq(true, w.check(100, 100)); eq(false, w.check(120, 100));
        eq(false, w.check(50, 100)); eq(false, w.check(100, 100)); // nach Ausgeben nicht erneut
        eq(false, w.check(100, 200)); eq(true, w.check(200, 200)); // neues Ziel
        eq(false, w.check(200, 150)); eq(false, w.check(200, 0)); // schon erreicht / entfernt
        w.reset(); eq(false, w.check(0, 50)); eq(true, w.check(60, 50));
        t.setGoals(500, 50000);
        eq(true, t.toJson().endsWith("\"sessionGoal\":500,\"totalGoal\":50000}"));
        t.setTotal(12345); s.save(t);
        eq("12.345", new String(Files.readAllBytes(new File(dir, "tickets.txt").toPath()), "UTF-8"));
        for (File f : dir.listFiles()) f.delete();
        dir.delete();
        // Webserver
        AlertQueue alerts = new AlertQueue();
        AlertSettings sounds = new AlertSettings(50, AlertSound.BELLS, AlertSound.CUSTOM);
        eq("{\"volume\":50,\"session\":\"bells\",\"total\":\"custom\"}", sounds.toJson());
        eq(LimitLevel.NORMAL, LimitLevel.of(89999, 100000, 90)); eq(LimitLevel.WARNING, LimitLevel.of(90000, 100000, 90));
        eq(LimitLevel.WARNING, LimitLevel.of(99999, 100000, 90)); eq(LimitLevel.FULL, LimitLevel.of(100000, 100000, 90));
        eq(LimitLevel.NORMAL, LimitLevel.of(-1, 100000, 90)); eq(LimitLevel.NORMAL, LimitLevel.of(500, -1, 90));
        File soundDir = Files.createTempDirectory("slumbersound").toFile();
        Files.write(new File(soundDir, "gesamt.ogg").toPath(), "ton".getBytes());
        eq("[]", alerts.toJson());
        for (int i = 1; i <= 7; i++) alerts.push(i % 2 == 0, i);
        String[] kept = alerts.toJson().split("\"id\":");
        eq(6, kept.length);
        eq(true, alerts.toJson().endsWith("\"type\":\"total\",\"goal\":7}]"));
        for (int i = 2; i < kept.length; i++) eq(true, Long.parseLong(kept[i].split(",")[0]) > Long.parseLong(kept[i - 1].split(",")[0]));
        OverlayStyle look = new OverlayStyle(0x121426, 20, 0xC9CBE0, 0xFFD75E, 0x7FE39A, 0x00000A);
        eq("{\"bg\":\"rgba(18,20,38,0.80)\",\"text\":\"#c9cbe0\",\"number\":\"#ffd75e\",\"session\":\"#7fe39a\",\"total\":\"#00000a\"}", look.toJson());
        eq(true, new OverlayStyle(0, 100, 0, 0, 0, 0).toJson().contains("rgba(0,0,0,0.00)"));
        int port = new OverlayServer(() -> OverlayStyle.response(t, look, alerts, sounds, "1"), () -> demoHistory(), soundDir, 0).getPort();
        eq(OverlayStyle.response(t, look, alerts, sounds, "1"), get(port, "/data"));
        eq(true, get(port, "/?nocap").contains("Slumber Tickets"));
        eq(true, get(port, "/alerts").contains("Gesamtziel erreicht!"));
        eq("ton", get(port, "/sound/total"));
        for (String missing : new String[]{"/sound/session", "/sound/../settings"}) {
            try { get(port, missing); throw new AssertionError(missing); } catch (FileNotFoundException expected) { checks++; }
        }
        System.out.println(checks + " Pruefungen OK");

        // Optional: Chatzeilen aus Logs nachspielen (stdin)
        if (a.length > 0 && a[0].equals("replay")) {
            TicketTracker r = new TicketTracker(); r.setTotal(0);
            BufferedReader in = new BufferedReader(new InputStreamReader(System.in, "UTF-8"));
            int hits = 0; String l;
            while ((l = in.readLine()) != null) if (r.onChat(l)) hits++;
            System.out.println("Replay: " + hits + " Treffer, +" + r.getSession() + ", Limit " + r.getCapacity());
        }
        if (a.length > 0 && a[0].equals("serve")) {
            TicketTracker d = new TicketTracker(); d.setTotal(12345); d.setCapacity(100000); d.onChat("+36 Slumber Tickets (Win)"); d.setGoals(50, 50000);
            long start = System.currentTimeMillis();
            OverlayStyle other = new OverlayStyle(0x5A0F3C, 60, 0xFFFFFF, 0x00E5FF, 0xFF8A00, 0xB388FF);
            new OverlayServer(() -> OverlayStyle.response(d, System.currentTimeMillis() - start < 30000 ? look : other, alerts, sounds, "1"), () -> demoHistory(), soundDir, 8978); for (int i = 0; i < 5; i++) {
                Thread.sleep(12000); alerts.push(true, 1245);
                Thread.sleep(200); alerts.push(false, 40000);
                Thread.sleep(24000);
            }
        }
    }
}
