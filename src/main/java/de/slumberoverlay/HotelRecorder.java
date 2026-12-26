package de.slumberoverlay;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.labymod.api.client.Minecraft;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.serializer.legacy.LegacyComponentSerializer;
import net.labymod.api.client.entity.Entity;
import net.labymod.api.client.entity.player.ClientPlayer;
import net.labymod.api.client.entity.player.Player;
import net.labymod.api.client.gui.screen.container.ContainerScreenView;
import net.labymod.api.client.gui.screen.container.ContainerSlotView;
import net.labymod.api.client.world.item.ItemStack;

/** Schreibt geoeffnete Menues und NPCs in der Naehe in eine Datei auf diesem PC. Laeuft nur auf Befehl. */
final class HotelRecorder {
    private static final int MAX_MENUS = 400, MAX_NPCS = 2000;
    private static final double RANGE_SQUARED = 12 * 12;
    private final Minecraft minecraft;
    private final File file;
    private final Set<String> menus = new HashSet<>(), npcs = new HashSet<>();
    private boolean active;

    HotelRecorder(Minecraft minecraft, File file) {
        this.minecraft = minecraft;
        this.file = file;
    }

    String toggle() {
        active = !active;
        if (!active) return "Aufnahme beendet: " + menus.size() + " Menues, " + npcs.size() + " NPC-Schilder.";
        menus.clear();
        npcs.clear();
        return "Aufnahme laeuft. Oeffne die Menues und geh zu den NPCs, danach nochmal /slumber aufnahme.";
    }

    void tick() throws IOException {
        if (!active || !minecraft.isIngame()) return;
        recordMenu();
        recordNpcs();
    }

    void chat(String line) throws IOException {
        if (active && TicketTracker.clean(line).startsWith("[NPC] ")) write("CHAT " + line + "\n");
    }

    private void recordMenu() throws IOException {
        ContainerScreenView view = ContainerScreenView.of(minecraft.minecraftWindow().currentScreen());
        if (view == null || menus.size() >= MAX_MENUS) return;
        StringBuilder out = new StringBuilder("== MENUE ").append(text(view.title())).append('\n');
        for (int i = 0; i < view.slotCount(); i++) {
            ContainerSlotView slot = view.slot(i);
            ItemStack stack = slot == null ? null : slot.itemStack();
            if (stack == null || stack.isAir()) continue;
            out.append("- ").append(slot.section()).append(' ').append(slot.sectionIndex()).append(" x").append(stack.getSize())
                    .append(' ').append(stack.getAsItem().getIdentifier()).append('\n');
            for (Component line : stack.getTooltipLines(false)) out.append("    ").append(text(line)).append('\n');
        }
        if (menus.add(out.toString())) write(out.toString());
    }

    private void recordNpcs() throws IOException {
        ClientPlayer self = minecraft.getClientPlayer();
        if (self == null || minecraft.clientWorld() == null) return;
        for (Entity entity : minecraft.clientWorld().getEntities()) {
            if (npcs.size() >= MAX_NPCS || entity == self || entity.position().distanceSquared(self.position()) > RANGE_SQUARED) continue;
            // Echte Spieler haben UUID-Version 4 und werden nicht aufgezeichnet
            if (entity instanceof Player && entity.getUniqueId().version() == 4) continue;
            String line = String.format(Locale.ROOT, "NPC %s | %s | %.1f %.1f %.1f%n", entity.entityId(), text(entity.nameComponent()),
                    entity.position().getX(), entity.position().getY(), entity.position().getZ());
            if (npcs.add(line)) write(line);
        }
    }

    private static String text(Component component) {
        return component == null ? "" : LegacyComponentSerializer.legacySection().serialize(component);
    }

    private void write(String text) throws IOException {
        Files.writeString(file.toPath(), text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
