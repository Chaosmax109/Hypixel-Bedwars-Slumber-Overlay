package de.slumberoverlay;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
import net.labymod.api.event.client.gui.screen.ContainerSlotClickEvent;
import net.labymod.api.util.math.vector.DoubleVector3;

/** Schreibt Menues, NPCs in der Naehe, den eigenen Weg, Klicks und Quest-Meldungen in eine Datei auf diesem PC. Laeuft nur auf Befehl. */
final class HotelRecorder {
    private static final int MAX_MENUS = 400, MAX_NPCS = 8000;
    private static final double RANGE_SQUARED = 12 * 12;
    private final Minecraft minecraft;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss.S"), NAME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final double MOVED_SQUARED = 0.5 * 0.5;
    private final File folder;
    private File file;
    private DoubleVector3 last;
    private final Set<String> menus = new HashSet<>(), npcs = new HashSet<>();
    private boolean active;

    HotelRecorder(Minecraft minecraft, File folder) {
        this.minecraft = minecraft;
        this.folder = folder;
    }

    String toggle() {
        active = !active;
        if (!active) return "Aufnahme beendet: " + menus.size() + " Menues, " + npcs.size() + " NPC-Schilder.";
        menus.clear();
        npcs.clear();
        last = null;
        file = new File(folder, "aufnahme-" + LocalDateTime.now().format(NAME) + ".txt");
        return "Aufnahme laeuft. Mitgeschrieben werden dein Weg, Klicks, Menues, NPCs und Quest-Meldungen. Zum Beenden nochmal /slumber aufnahme.";
    }

    void tick() throws IOException {
        if (!active || !minecraft.isIngame()) return;
        recordPosition();
        recordMenu();
        recordNpcs();
    }

    void chat(String line) throws IOException {
        if (active && HotelRules.questChat(line)) event("CHAT " + line);
    }

    void interact(String type) throws IOException {
        ClientPlayer self = minecraft.getClientPlayer();
        if (!active || self == null) return;
        event("KLICK " + type + " " + place(self));
    }

    void menuClick(ContainerSlotClickEvent click) throws IOException {
        if (!active) return;
        ContainerSlotView slot = click.slot();
        ItemStack stack = slot == null ? null : slot.itemStack();
        String item = stack == null || stack.isAir() ? "leer" : text(stack.getDisplayName());
        event("MENUEKLICK " + click.type() + (click.isSecondary() ? " rechts" : " links") + " | " + text(click.view().title()) + " | " + item);
    }

    void worldChanged() throws IOException {
        if (active) event("WELTWECHSEL");
    }

    private void recordPosition() throws IOException {
        ClientPlayer self = minecraft.getClientPlayer();
        if (self == null) return;
        DoubleVector3 now = new DoubleVector3(self.position().getX(), self.position().getY(), self.position().getZ());
        if (last != null && now.distanceSquared(last) < MOVED_SQUARED) return;
        last = now;
        event("WEG " + place(self));
    }

    private static String place(ClientPlayer self) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f Blick %.0f %.0f", self.position().getX(), self.position().getY(),
                self.position().getZ(), self.getRotationYaw(), self.getRotationPitch());
    }

    private void event(String text) throws IOException { write("@" + LocalTime.now().format(CLOCK) + " " + text + "\n"); }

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
        if (menus.add(out.toString())) {
            event("MENUE");
            write(out.toString());
        }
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
            if (npcs.add(line)) write("@" + LocalTime.now().format(CLOCK) + " " + line);
        }
    }

    private static String text(Component component) {
        return component == null ? "" : LegacyComponentSerializer.legacySection().serialize(component);
    }

    private void write(String text) throws IOException {
        Files.writeString(file.toPath(), text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
