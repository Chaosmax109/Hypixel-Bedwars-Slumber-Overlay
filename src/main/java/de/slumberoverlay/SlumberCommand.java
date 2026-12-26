package de.slumberoverlay;

import java.util.List;
import java.util.Locale;
import net.labymod.api.client.chat.command.Command;

/** /slumber [goal session|gesamt ZAHL|aus | goal bis KONTOSTAND | alert session|gesamt | sync | set ZAHL | reset | verlauf | aufnahme | debug] */
public class SlumberCommand extends Command {
    private static final String USAGE =
            "/slumber [goal <session|gesamt> <Zahl|aus> | goal bis <Kontostand> | alert <session|gesamt> | sync | set <Zahl> | reset | verlauf | aufnahme | debug]";
    private final SlumberAddon addon;

    SlumberCommand(SlumberAddon addon) {
        super("slumber");
        this.addon = addon;
    }

    @Override public boolean execute(String prefix, String[] args) {
        displayMessage("\u00a7e[Slumber] \u00a7f" + answer(args));
        return true;
    }

    @Override public List<String> complete(String[] args) { return Completions.complete(args); }

    private String answer(String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "":
                return addon.status();
            case "goal":
            case "ziel":
                return args.length == 3 ? goal(args[1].toLowerCase(Locale.ROOT), args[2]) : USAGE;
            case "alert":
                if (args.length != 2) return USAGE;
                String type = args[1].toLowerCase(Locale.ROOT);
                if (type.equals("session")) return addon.testAlert(true);
                return isTotal(type) ? addon.testAlert(false) : USAGE;
            case "set":
                long value = args.length == 2 ? Goals.parse(args[1]) : -1;
                return value < 0 || !Character.isDigit(args[1].charAt(0)) ? USAGE : addon.setTotal(value);
            case "sync":
                return addon.sync();
            case "reset":
                return addon.resetSession();
            case "verlauf":
                return addon.historyInfo();
            case "aufnahme":
                return addon.toggleRecording();
            case "debug":
                return addon.writeDebug();
            case "move":
            case "hud":
                return "Die Anzeige verschiebst und schaltest du jetzt in Labys Widget-Editor (Widget \"Slumber Tickets\").";
            default:
                return USAGE;
        }
    }

    private static boolean isTotal(String s) { return s.equals("gesamt") || s.equals("total"); }

    private String goal(String which, String input) {
        long goal = Goals.parse(input);
        boolean session = which.equals("session");
        if (which.equals("bis")) return goal > 0 ? addon.setSessionGoalUntil(goal) : USAGE;
        if (goal < 0 || !(session || isTotal(which))) return USAGE;
        return addon.setGoal(session, goal);
    }
}
