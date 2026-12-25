package de.slumberoverlay;

import java.util.ArrayList;
import java.util.List;
import net.labymod.api.client.Minecraft;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.serializer.plain.PlainTextComponentSerializer;
import net.labymod.api.client.entity.player.Inventory;
import net.labymod.api.client.scoreboard.DisplaySlot;
import net.labymod.api.client.scoreboard.Scoreboard;
import net.labymod.api.client.scoreboard.ScoreboardObjective;
import net.labymod.api.client.scoreboard.ScoreboardScore;
import net.labymod.api.client.scoreboard.ScoreboardTeam;
import net.labymod.api.client.world.item.ItemStack;

/** Liest Scoreboard und Inventar ueber die Laby-API. */
final class GameReader {
    private static final int INVENTORY_SLOTS = 36;
    private final Minecraft minecraft;
    private String source = "";

    GameReader(Minecraft minecraft) { this.minecraft = minecraft; }

    private static String plain(Component c) {
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** Erste Zeile ist der Titel. Leer, wenn keine Sidebar angezeigt wird. */
    List<String> sidebar() {
        List<String> lines = new ArrayList<>();
        Scoreboard board = minecraft.getScoreboard();
        ScoreboardObjective objective = board == null ? null : board.getObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return lines;
        lines.add(plain(objective.getTitle()));
        for (ScoreboardScore score : board.getScores(objective)) {
            String name = score.getName();
            ScoreboardTeam team = board.teamByEntry(name);
            lines.add(team == null ? name : plain(team.getPrefix()) + name + plain(team.getSuffix()));
        }
        return lines;
    }

    List<List<String>> inventoryTooltips(boolean walletOnly) {
        List<List<String>> result = new ArrayList<>();
        if (minecraft.getClientPlayer() == null) return result;
        Inventory inventory = minecraft.getClientPlayer().inventory();
        for (int i = 0; i < INVENTORY_SLOTS; i++) {
            ItemStack stack = inventory.itemStackAt(i);
            if (stack == null || stack.isAir()) continue;
            if (walletOnly && !plain(stack.getDisplayName()).contains("Wallet")) continue;
            List<String> lines = new ArrayList<>();
            for (Component line : stack.getTooltipLines(false)) lines.add(plain(line));
            result.add(lines);
        }
        return result;
    }

    /** Woher die zuletzt gelesenen Zeilen stammen. */
    String source() { return source; }

    /** Zeilen, in denen der Kontostand stehen kann. */
    List<String> balanceLines() {
        List<String> sidebar = sidebar();
        if (!sidebar.isEmpty()) {
            String title = TicketTracker.clean(sidebar.get(0)).toUpperCase();
            if (title.contains("BED WARS") || title.contains("SLUMBER")) {
                for (String line : sidebar) {
                    if (TicketTracker.clean(line).contains("Ticket")) {
                        source = "Scoreboard";
                        return sidebar;
                    }
                }
            }
        }
        List<List<String>> wallets = inventoryTooltips(true);
        source = "Slumber Wallet";
        return wallets.isEmpty() ? new ArrayList<>() : wallets.get(0);
    }
}
