package de.slumberoverlay;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class GameTrackerTest {
    static final String START = "     Protect your bed and destroy the enemy beds.", OUT = "\u00a7cYou have been eliminated!",
            TEAM = "TEAM ELIMINATED > Blue Team has been eliminated!", BOX = "   1st Killer - [VIP] Abc - 5",
            WIN = "+36 Slumber Tickets (Win)", TOKENS = "+60 tokens! (Win)", WORLD = "@world";
    static int checks;

    static GameTracker play(String... lines) {
        GameTracker g = new GameTracker();
        for (String l : lines) feed(g, l);
        return g;
    }
    static void feed(GameTracker g, String l) { if (l.equals(WORLD)) g.onWorldChange(); else g.onChat(l); }
    static void is(int played, int won, int lost, GameTracker g) {
        String want = played + "/" + won + "/" + lost, got = g.getPlayed() + "/" + g.getWon() + "/" + g.getLost();
        if (!want.equals(got)) throw new AssertionError("Pruefung " + (checks + 1) + ": erwartet " + want + ", war " + got);
        checks++;
    }

    public static void main(String[] a) throws Exception {
        if (a.length > 0) { replay(); return; }
        is(1, 0, 0, play(START));
        is(1, 1, 0, play(START, TEAM, BOX, WIN, TOKENS, TEAM, WORLD));
        is(1, 1, 0, play(START, BOX, "+0 Slumber Tickets! (Full) [Toggle Warning]", TOKENS));
        is(1, 0, 1, play(START, OUT, "", TEAM, TEAM, BOX));
        is(1, 0, 0, play(START, OUT, "Abc was killed by Def. FINAL KILL!", TEAM)); // Team spielt noch
        is(1, 1, 0, play(START, OUT, "Abc: gg", TEAM, BOX, WIN));                  // Team gewinnt ohne mich
        is(1, 0, 1, play(START, OUT, "Abc: gg", BOX, WORLD));
        is(1, 0, 1, play(START, OUT, "Abc: gg", WORLD));
        is(1, 1, 0, play(START, WORLD, WORLD, BOX, WIN));                          // Rejoin
        is(1, 0, 0, play(START, WORLD, BOX, TOKENS));                              // anderes Spiel
        is(2, 0, 1, play(START, WORLD, START));                                    // lebend verlassen
        is(0, 0, 0, play(BOX, WIN, OUT, TEAM));
        is(0, 0, 0, play("[VIP] Abc: Protect your bed and destroy the enemy beds."));
        GameTracker g = play(START, BOX, WIN); g.reset(); is(0, 0, 0, g);
        g = play(START, BOX, WIN, START); g.reset(); is(1, 0, 0, g); feed(g, BOX); feed(g, WIN); is(1, 1, 0, g);
        System.out.println(checks + " Spiele-Pruefungen OK");
    }

    static void replay() throws Exception {
        GameTracker g = new GameTracker();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, "UTF-8"));
        for (String l; (l = in.readLine()) != null; ) feed(g, l);
        System.out.println("Replay: " + g.getPlayed() + " Spiele, " + g.getWon() + " Siege, " + g.getLost() + " Niederlagen");
    }
}
