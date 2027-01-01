package de.slumberoverlay;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.labymod.api.event.client.gui.screen.ContainerSlotClickEvent;
import net.labymod.api.Constants;
import net.labymod.api.addon.LabyAddon;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.models.addon.annotation.AddonMain;
import net.labymod.api.notification.Notification;

@AddonMain
public class SlumberAddon extends LabyAddon<SlumberConfig> {
    private static SlumberAddon instance;
    private final TicketTracker tracker = new TicketTracker();
    private final GameTracker games = new GameTracker();
    private final AlertQueue alerts = new AlertQueue();
    private final Goals.Watcher sessionWatcher = new Goals.Watcher();
    private final Goals.Watcher totalWatcher = new Goals.Watcher();
    private final History history = new History();
    private HotelRecorder recorder;
    private HotelMarkers markers;
    private boolean glowRegistered;
    private String boon = "";
    private boolean minionFilled = true; // unbekannt gilt als voll, das Menue oder Einsammeln korrigiert es
    private List<String> questNpcs = List.of();
    private GameReader reader;
    private Store store;
    private Icon icon;
    private String serverInfo;
    private File soundDir;
    private boolean syncPending;

    @Override protected void enable() {
        instance = this;
        registerSettingCategory();
        icon = Icon.texture(resource("textures/icon.png"));
        reader = new GameReader(labyAPI().minecraft());
        File dir = Constants.Files.CONFIGS.resolve("slumberoverlay").toFile();
        soundDir = new File(dir, "sounds");
        if (!soundDir.isDirectory() && !soundDir.mkdirs()) logger().warn("Sound-Ordner fehlt: " + soundDir);
        store = new Store(dir, labyAPI().minecraft().sessionAccessor().getSession().getUsername());
        recorder = new HotelRecorder(labyAPI().minecraft(), dir);
        try {
            store.load(tracker);
            history.load(store.historyFile);
            Properties hotel = store.loadHotel();
            boon = hotel.getProperty("total", "");
            minionFilled = Boolean.parseBoolean(hotel.getProperty("minion", "true"));
            String quests = hotel.getProperty("quests", "");
            if (!quests.isEmpty()) questNpcs = List.of(quests.split("\\|"));
        } catch (IOException | NumberFormatException e) {
            logger().error("Gespeicherter Kontostand ist nicht lesbar", e);
        }
        setGoal(true, 0); // Jeder Spielstart ist eine neue Session, das alte Session-Ziel gilt nicht mehr
        try {
            serverInfo = "http://127.0.0.1:" + new OverlayServer(this::overlayData, () -> history.toJson(LocalDate.now(), configuration().chartDays().get()), soundDir, store.loadPort()).getPort() + "/";
            logger().info("OBS-Overlay: " + serverInfo);
        } catch (IOException | IllegalArgumentException e) {
            serverInfo = "nicht verfuegbar (" + e.getMessage() + ")";
            logger().error("OBS-Overlay konnte nicht gestartet werden", e);
        }
        markers = new HotelMarkers(labyAPI().minecraft(), this);
        registerWidgets();
        registerListener(new SlumberListener(this));
        registerCommand(new SlumberCommand(this));
    }

    @Override protected Class<SlumberConfig> configurationClass() { return SlumberConfig.class; }

    static SlumberAddon instance() { return instance; }
    TicketTracker tracker() { return tracker; }
    GameTracker games() { return games; }
    GameReader reader() { return reader; }
    HotelMarkers markers() { return markers; }
    boolean active() { return configuration().enabled().get(); }

    private void registerWidgets() {
        widget("slumbertickets", "Slumber Tickets", this::ticketText, this::active);
        widget("slumbersession", "Session", () -> "+" + Goals.format(tracker.getSession()), this::active);
        widget("slumbersessiongoal", "Session-Ziel", () -> progress(tracker.getSession(), tracker.getSessionGoal()),
                () -> active() && tracker.getSessionGoal() > 0);
        widget("slumbertotalgoal", "Gesamtziel", () -> progress(tracker.getTotal(), tracker.getTotalGoal()),
                () -> active() && tracker.getTotalGoal() > 0);
        widget("slumbergames", "Spiele", games::getPlayed, this::active);
        widget("slumberwins", "Siege", games::getWon, this::active);
        widget("slumberlosses", "Niederlagen", games::getLost, this::active);
        widget("slumberboon", "Boons", () -> boon.isEmpty() ? "Boon Collection \u00f6ffnen" : boon, this::active);
        labyAPI().hudWidgetRegistry().register(new HistoryWidget(history, icon, () -> configuration().chartRgb(), () -> configuration().chartDays().get(), this::active));
    }

    private void widget(String id, String label, Supplier<Object> value, BooleanSupplier visible) {
        labyAPI().hudWidgetRegistry().register(new SlumberHudWidget(id, label, icon, value, visible));
    }

    private Object ticketText() {
        long total = tracker.getTotal(), capacity = tracker.getCapacity();
        String text = total < 0 ? "?" : Goals.format(total);
        if (capacity > 0 && configuration().showLimit().get()) text += " / " + Goals.format(capacity);
        Integer color = configuration().limitColor(total, capacity);
        // Laby faerbt nur den aeusseren Text um, deshalb steckt die eigene Farbe im inneren
        return color == null ? text : Component.empty().append(Component.text(text, TextColor.color(color)));
    }

    private static String progress(long value, long goal) {
        if (goal <= 0) return "-";
        return (value < 0 ? "?" : Goals.format(value)) + " / " + Goals.format(goal) + " (" + Goals.percent(value, goal) + "%)";
    }

    void updateGoals() {
        long sessionGoal = Math.max(0, Goals.parse(configuration().sessionGoal().get()));
        if (tracker.getBalanceTarget() > 0 && sessionGoal != tracker.getCalculatedGoal()) {
            tracker.setBalanceTarget(0, 0); // Ziel von Hand geaendert, Rechner nicht mehr zustaendig
            save();
        }
        tracker.setGoals(sessionGoal,
                Math.max(0, Goals.parse(configuration().totalGoal().get())));
        if (sessionWatcher.check(tracker.getSession(), tracker.getSessionGoal())) {
            notifyReached(true, tracker.getSessionGoal());
        }
        if (totalWatcher.check(tracker.getTotal(), tracker.getTotalGoal())) {
            notifyReached(false, tracker.getTotalGoal());
        }
    }

    private String overlayData() {
        return OverlayStyle.response(tracker, configuration().overlayStyle(), alerts,
                configuration().alertSettings(), addonInfo().getVersion());
    }

    private void notifyReached(boolean session, long goal) {
        if (configuration().obsAlerts().get()) alerts.push(session, goal);
        if (!configuration().goalNotification().get()) return;
        Notification.builder()
                .title(Component.text(session ? "Session-Ziel erreicht!" : "Gesamtziel erreicht!"))
                .text(Component.text(Goals.format(goal) + " Slumber Tickets"))
                .icon(icon)
                .duration(8000)
                .buildAndPush();
    }

    /** Uebernimmt den Stand, den Hypixel gerade anzeigt. Laeuft regelmaessig und nach jedem Join neu. */
    boolean readBalance() {
        if (!tracker.onObserved(reader.balanceLines())) return false;
        recalculateGoal();
        save();
        if (syncPending) {
            syncPending = false;
            displayMessage("\u00a7e[Slumber] \u00a7f" + syncedText());
        }
        return true;
    }

    private String syncedText() {
        String text = "Kontostand abgeglichen: " + Goals.format(tracker.getTotal()) + " Tickets (Quelle: " + reader.source() + ").";
        if (tracker.getBalanceTarget() <= 0) return text;
        long missing = tracker.getBalanceTarget() - tracker.getTotal();
        return text + (missing > 0
                ? " Noch " + Goals.format(missing) + " bis " + Goals.format(tracker.getBalanceTarget())
                        + ", Session-Ziel: " + Goals.format(tracker.getSessionGoal()) + "."
                : " Wunschstand " + Goals.format(tracker.getBalanceTarget()) + " ist erreicht.");
    }

    /** Passt das berechnete Session-Ziel an, wenn sich der Kontostand anders als durch Verdienen geaendert hat. */
    private void recalculateGoal() {
        updateGoals(); // zuerst pruefen, ob das Ziel inzwischen von Hand geaendert wurde
        long target = tracker.getBalanceTarget();
        if (target <= 0) return;
        long goal = Goals.recalculate(target, tracker.getTotal(), tracker.getSession());
        if (goal < 0 || goal == tracker.getCalculatedGoal()) return;
        boolean wasOpen = tracker.getSession() < tracker.getCalculatedGoal();
        applyCalculatedGoal(target, goal);
        // Der Abgleich kann Tickets finden, die nicht im Chat standen. Der Watcher meldet geaenderte Ziele nicht.
        if (wasOpen && goal > 0 && tracker.getSession() >= goal) notifyReached(true, goal);
    }

    private void applyCalculatedGoal(long target, long goal) {
        setGoal(true, goal); // vergisst den bisherigen Wunschstand
        tracker.setBalanceTarget(target, goal);
        save();
    }

    /** Abgleich auf Wunsch. Zeigt Hypixel hier nichts an, wird er beim naechsten Mal nachgeholt. */
    String sync() {
        tracker.forgetObservation();
        syncPending = false;
        if (labyAPI().minecraft().isIngame() && readBalance()) return syncedText();
        syncPending = true;
        return "Hier zeigt Hypixel keinen Kontostand an. Er wird uebernommen, sobald du in der Bed-Wars-Lobby bist.";
    }

    void syncFromMenu() { menuNotification(sync()); }

    /** Zaehlt eine Chat-Zeile und schreibt Verdientes in den Tagesverlauf. */
    void onChat(String text) {
        long played = games.getPlayed();
        games.onChat(text);
        if (games.getPlayed() > played) setMinionFilled(true); // jede Runde fuellt den Minion
        if (HotelRules.minionEmptied(text)) setMinionFilled(false);
        long before = tracker.getSession();
        if (tracker.onChat(text)) {
            save();
            history.add(LocalDate.now(), tracker.getSession() - before);
            try {
                history.save(store.historyFile);
            } catch (IOException e) {
                logger().error("Verlauf konnte nicht gespeichert werden", e);
            }
        }
        record(() -> recorder.chat(text));
    }

    void recordInteract(String type) { record(() -> recorder.interact(type)); }

    void recordMenuClick(ContainerSlotClickEvent event) { record(() -> recorder.menuClick(event)); }

    void recordWorldChange() { record(recorder::worldChanged); }

    void recordTick() { record(recorder::tick); }

    private interface Recording { void run() throws IOException; }

    private void record(Recording step) {
        try {
            step.run();
        } catch (IOException | RuntimeException e) {
            logger().error("Aufnahme abgebrochen", e);
            displayMessage("\u00a7e[Slumber] \u00a7f" + recorder.toggle() + " Grund: " + e);
        }
    }

    /** Erst im Spiel, weil Laby 3D-Objekte nur im Render-Thread annimmt. */
    void registerGlow() {
        if (glowRegistered) return;
        glowRegistered = true;
        try {
            NpcGlow.register(() -> active() ? markers.npcs() : List.of());
        } catch (RuntimeException e) {
            logger().error("NPC-Marker sind nicht verfuegbar", e);
        }
    }

    void boonFound(String text) {
        if (text.equals(boon)) return;
        boon = text;
        saveHotel();
    }

    boolean minionFilled() { return minionFilled; }

    void setMinionFilled(boolean filled) {
        if (filled == minionFilled) return;
        minionFilled = filled;
        saveHotel();
    }

    List<String> questNpcs() { return questNpcs; }

    void setQuestNpcs(List<String> npcs) {
        if (npcs.equals(questNpcs)) return;
        questNpcs = List.copyOf(npcs);
        saveHotel();
    }

    private void saveHotel() {
        try {
            store.saveHotel(boon, minionFilled, questNpcs);
        } catch (IOException e) {
            logger().error("Hotel-Daten konnten nicht gespeichert werden", e);
        }
    }

    String toggleRecording() { return recorder.toggle(); }

    String historyInfo() { return "Ticket-Diagramm: " + serverInfo + "history (Browser oder OBS), im Spiel als Widget Slumber Verlauf."; }

    void openHistory() { labyAPI().minecraft().chatExecutor().openUrl(serverInfo + "history"); }

    void save() {
        try {
            store.save(tracker);
        } catch (IOException e) {
            logger().error("Slumber Tickets konnten nicht gespeichert werden", e);
        }
    }

    String status() {
        String total = tracker.getTotal() < 0 ? "unbekannt (/slumber set <Zahl>)" : Goals.format(tracker.getTotal());
        return "Tickets: " + total + goalText(tracker.getTotalGoal())
                + ", Session: +" + Goals.format(tracker.getSession()) + goalText(tracker.getSessionGoal())
                + ", Spiele: " + games.getPlayed() + " (" + games.getWon() + " Siege, " + games.getLost() + " Niederlagen)"
                + ". OBS: " + serverInfo;
    }

    private static String goalText(long goal) { return goal > 0 ? " (Ziel " + Goals.format(goal) + ")" : ""; }

    String setGoal(boolean session, long goal) {
        if (session) tracker.setBalanceTarget(0, 0);
        (session ? configuration().sessionGoal() : configuration().totalGoal()).set(goal == 0 ? "" : Long.toString(goal));
        saveConfiguration();
        updateGoals();
        save();
        String name = session ? "Session-Ziel" : "Gesamtziel";
        return goal == 0 ? name + " entfernt." : name + ": " + Goals.format(goal) + " Tickets.";
    }

    /** Rechnet das Session-Ziel so aus, dass am Ende der gewuenschte Kontostand erreicht ist. */
    String setSessionGoalUntil(long target) {
        long total = tracker.getTotal(), capacity = tracker.getCapacity();
        if (total < 0) return "Dein Kontostand ist noch unbekannt. Nutze erst /slumber sync in der Bed-Wars-Lobby.";
        if (target <= total) return "Du hast schon " + Goals.format(total) + " Tickets. Das Ziel muss hoeher sein.";
        if (capacity > 0 && target > capacity) return "Dein Wallet fasst nur " + Goals.format(capacity) + " Tickets.";
        applyCalculatedGoal(target, Goals.sessionGoalFor(target, total, tracker.getSession()));
        return "Noch " + Goals.format(target - total) + " Tickets bis " + Goals.format(target)
                + ". Session-Ziel: " + Goals.format(tracker.getSessionGoal()) + ".";
    }

    void calculateSessionGoalFromMenu() {
        long target = Goals.parse(configuration().sessionTarget().get());
        menuNotification(target > 0 ? setSessionGoalUntil(target) : "Trag zuerst deinen Wunsch-Kontostand ein, z. B. 30000 oder 30k.");
    }

    String setTotal(long value) {
        tracker.setTotal(value);
        recalculateGoal();
        save();
        return "Kontostand auf " + Goals.format(value) + " gesetzt.";
    }

    String testAlert(boolean session) {
        long goal = session ? tracker.getSessionGoal() : tracker.getTotalGoal();
        alerts.push(session, goal > 0 ? goal : session ? 500 : 50000);
        return "Test-Alert an OBS gesendet (Quelle: " + serverInfo + "alerts).";
    }

    String resetSession() {
        tracker.resetSession();
        sessionWatcher.reset();
        games.reset();
        setGoal(true, 0);
        return "Session und Session-Ziel zurueckgesetzt.";
    }

    void resetSessionFromMenu() {
        resetSession();
        menuNotification("Session und Session-Ziel zurueckgesetzt.");
    }

    private void menuNotification(String text) {
        Notification.builder().title(Component.text("SlumberOverlay")).text(Component.text(text)).icon(icon).buildAndPush();
    }

    void openSoundFolder() { labyAPI().minecraft().chatExecutor().openFile(soundDir.getAbsolutePath()); }

    String writeDebug() {
        List<String> out = new ArrayList<>();
        out.add("== Scoreboard");
        out.addAll(reader.sidebar());
        for (List<String> tooltip : reader.inventoryTooltips(false)) {
            out.add("== Item");
            out.addAll(tooltip);
        }
        try {
            return "Gespeichert: " + store.writeDebug(out).getAbsolutePath();
        } catch (IOException e) {
            return "Fehler: " + e.getMessage();
        }
    }
}
