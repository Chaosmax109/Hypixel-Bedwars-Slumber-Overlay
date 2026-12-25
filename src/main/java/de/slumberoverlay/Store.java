package de.slumberoverlay;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/** Speichert Kontostand und Einstellungen und schreibt die Textdatei fuer OBS. */
public class Store {
    public final File dir;
    private final File accountFile;

    public Store(File dir, String account) {
        this.dir = dir;
        this.accountFile = new File(dir, "account-" + account.replaceAll("[^A-Za-z0-9_]", "_") + ".properties");
        dir.mkdirs();
    }

    public int loadPort() throws IOException {
        File f = new File(dir, "settings.properties");
        Properties p = read(f);
        if (p.getProperty("port") == null) {
            p.setProperty("port", "8977");
            write(f, p);
        }
        return Integer.parseInt(p.getProperty("port").trim());
    }

    public void load(TicketTracker t) throws IOException {
        Properties p = read(accountFile);
        t.setTotal(Long.parseLong(p.getProperty("total", "-1")));
        t.setCapacity(Long.parseLong(p.getProperty("capacity", "-1")));
        t.setBalanceTarget(Long.parseLong(p.getProperty("balanceTarget", "0")),
                Long.parseLong(p.getProperty("calculatedGoal", "0")));
    }

    public void save(TicketTracker t) throws IOException {
        Properties p = new Properties();
        p.setProperty("total", Long.toString(t.getTotal()));
        p.setProperty("capacity", Long.toString(t.getCapacity()));
        p.setProperty("balanceTarget", Long.toString(t.getBalanceTarget()));
        p.setProperty("calculatedGoal", Long.toString(t.getCalculatedGoal()));
        write(accountFile, p);
        String text = t.getTotal() < 0 ? "?" : String.format(Locale.GERMANY, "%,d", t.getTotal());
        Files.write(new File(dir, "tickets.txt").toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    public File writeDebug(List<String> lines) throws IOException {
        File f = new File(dir, "debug.txt");
        Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
        return f;
    }

    private static Properties read(File f) throws IOException {
        Properties p = new Properties();
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) { p.load(in); }
        }
        return p;
    }

    private static void write(File f, Properties p) throws IOException {
        try (OutputStream out = new FileOutputStream(f)) { p.store(out, null); }
    }
}
