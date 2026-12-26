package de.slumberoverlay;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.time.LocalDate;

public class HistoryTest {
    static int checks;
    static void eq(Object want, Object got) {
        if (!want.equals(got)) throw new AssertionError("Pruefung " + (checks + 1) + ": erwartet " + want + ", war " + got);
        checks++;
    }

    public static void main(String[] a) throws Exception {
        if (a.length == 2 && a[0].equals("import")) { importLogs(new File(a[1])); return; }
        LocalDate today = LocalDate.of(2026, 12, 26);
        History h = new History();
        eq(7, h.lastDays(today, 7).size()); eq(0L, h.lastDays(today, 7).get(6).earned());
        h.add(today, 36); h.add(today, 9); h.add(today, 0); h.add(today.minusDays(6), 5); h.add(today.minusDays(7), 99);
        eq(45L, h.lastDays(today, 7).get(6).earned()); eq(5L, h.lastDays(today, 7).get(0).earned()); eq("Sa", h.lastDays(today, 7).get(6).label());
        eq(0L, h.lastDays(today.plusDays(1), 7).get(6).earned()); eq(45L, h.lastDays(today.plusDays(1), 7).get(5).earned());
        eq(true, h.toJson(today, 7).endsWith("{\"date\":\"2026-12-26\",\"label\":\"Sa\",\"earned\":45}]"));
        File f = new File(Files.createTempDirectory("slumberhistory").toFile(), "h.properties");
        h.save(f);
        Files.writeString(f.toPath(), Files.readString(f.toPath()) + "kaputt=x\n");
        History loaded = new History(); loaded.load(f);
        eq(h.toJson(today, 7), loaded.toJson(today, 7));
        h.add(today.plusDays(100), 1); eq(0L, h.lastDays(today, 7).get(6).earned());
        eq(1, h.lastDays(today, 1).size()); eq(today, h.lastDays(today, 1).get(0).date()); eq(today.minusDays(2), h.lastDays(today, 3).get(0).date());
        eq(7, h.lastDays(today, 99).size()); eq(1, h.lastDays(today, 0).size()); eq("Heute", History.title(1)); eq("3 Tage", History.title(3));
        System.out.println(checks + " Verlauf-Pruefungen OK");
    }

    /** Zeilen "JJJJ-MM-TT<Tab>Chattext" von stdin in eine neue Verlaufsdatei uebernehmen. */
    static void importLogs(File target) throws Exception {
        if (target.exists()) throw new IllegalStateException("Verlauf existiert schon: " + target);
        History h = new History(); TicketTracker t = new TicketTracker();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, "UTF-8"));
        for (String l; (l = in.readLine()) != null; ) {
            String[] p = l.split("\t", 2);
            long before = t.getSession();
            if (p.length == 2 && t.onChat(p[1])) h.add(LocalDate.parse(p[0]), t.getSession() - before);
        }
        h.save(target);
        System.out.println(h.toJson(LocalDate.now(), 7));
    }
}
