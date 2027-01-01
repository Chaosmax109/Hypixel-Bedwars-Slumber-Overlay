package de.slumberoverlay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.labymod.api.client.Minecraft;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.entity.Entity;
import net.labymod.api.client.gfx.pipeline.renderer.text.FontFlags;
import net.labymod.api.client.gui.screen.container.ContainerScreenView;
import net.labymod.api.client.gui.screen.container.ContainerSlotView;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.render.font.RenderableComponent;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.event.client.gui.screen.ContainerScreenRenderEvent;
import net.labymod.api.event.client.render.item.GuiItemLocation;
import net.labymod.api.event.client.render.item.ItemSlotBackgroundRenderEvent;

/** Sucht, was im Slumber Hotel markiert werden soll, und faerbt die Menuefelder. */
final class HotelMarkers {
    private static final int SLOT = 16, STATUS_HEIGHT = 14;
    /** Schilder schweben so weit ueber den Fuessen des NPCs. */
    private static final double SIGN_OFFSET = 0.2;
    /** Tuerschilder haengen auf halber Hoehe der Tuer. */
    private static final double DOOR_SIGN_HEIGHT = 1.5;
    private final Minecraft minecraft;
    private final SlumberConfig config;
    private final SlumberAddon addon;
    private Map<Integer, Integer> slotColors = Map.of();
    private List<NpcGlow.Marker> npcs = List.of();
    private boolean inventoryOpen;

    HotelMarkers(Minecraft minecraft, SlumberAddon addon) {
        this.minecraft = minecraft;
        this.config = addon.configuration();
        this.addon = addon;
    }

    List<NpcGlow.Marker> npcs() { return npcs; }

    void clear() {
        inventoryOpen = false;
        slotColors = Map.of();
        npcs = List.of();
    }

    void scanMenu() {
        ContainerScreenView view = ContainerScreenView.of(minecraft.minecraftWindow().currentScreen());
        String title = view == null ? "" : GameReader.plain(view.title());
        inventoryOpen = HotelRules.isMenu(title, HotelRules.INVENTORY);
        boolean inventory = inventoryOpen && config.markTradable().get();
        boolean cosmetics = HotelRules.isMenu(title, HotelRules.COSMETICS) && config.markPurchasable().get();
        boolean boons = HotelRules.isMenu(title, HotelRules.BOONS);
        boolean minion = HotelRules.isMinionMenu(title);
        boolean quests = HotelRules.isMenu(title, HotelRules.QUEST_LOG);
        if (!inventory && !cosmetics && !boons && !minion && !quests) {
            slotColors = Map.of();
            return;
        }
        Map<Integer, Integer> found = new HashMap<>();
        List<List<String>> items = new ArrayList<>();
        for (int i = 0; i < view.slotCount(); i++) {
            ContainerSlotView slot = view.slot(i);
            ItemStack stack = slot == null || slot.isPlayerInventory() ? null : slot.itemStack();
            if (stack == null || stack.isAir()) continue;
            List<String> tooltip = new ArrayList<>();
            for (Component line : stack.getTooltipLines(false)) tooltip.add(GameReader.plain(line));
            items.add(tooltip);
            if (inventory && HotelRules.tradable(tooltip)) found.put(slot.index(), config.tradableRgb());
            if (cosmetics && HotelRules.purchasable(tooltip)) found.put(slot.index(), config.purchasableRgb());
            String boon = boons ? HotelRules.multiplier(tooltip) : null;
            if (boon != null) addon.boonFound(boon);
        }
        Boolean filled = minion ? HotelRules.minionFilled(items) : null;
        if (filled != null) addon.setMinionFilled(filled);
        List<String> questNpcs = quests ? HotelRules.questNpcs(items) : null;
        if (questNpcs != null) addon.setQuestNpcs(questNpcs);
        slotColors = found;
    }

    void scanNpcs() {
        List<NpcGlow.Marker> found = new ArrayList<>();
        if (config.markNpcs().get() && minecraft.isIngame() && minecraft.clientWorld() != null) {
            for (Entity entity : minecraft.clientWorld().getEntities()) {
                ResourceLocation type = entity.entityId(); // fehlt in 1.8.9 bei manchen Figuren
                if (type == null || !type.getPath().equals("armor_stand")) continue;
                String name = GameReader.plain(entity.nameComponent());
                if (addon.minionFilled() && HotelRules.strip(name).equals(HotelRules.MINION_OWNER)) {
                    // Hier gibt es nur das Namensschild, es haengt etwas tiefer als die anderen Schilder
                    found.add(NpcGlow.Marker.npc(entity.position().getX(), entity.position().getY() + SIGN_OFFSET,
                            entity.position().getZ(), config.npcCollectRgb()));
                    continue;
                }
                if (addon.minionFilled() && HotelRules.strip(name).equals(HotelRules.MINION_DOOR)) {
                    found.add(NpcGlow.Marker.door(entity.position().getX(), entity.position().getY() - DOOR_SIGN_HEIGHT,
                            entity.position().getZ(), config.npcCollectRgb()));
                    continue;
                }
                if (addon.questNpcs().contains(HotelRules.strip(name))) {
                    found.add(NpcGlow.Marker.npc(entity.position().getX(), entity.position().getY() + SIGN_OFFSET,
                            entity.position().getZ(), config.npcQuestRgb()));
                    continue;
                }
                HotelRules.Sign sign = HotelRules.sign(name);
                if (sign == HotelRules.Sign.NONE) continue;
                found.add(NpcGlow.Marker.npc(entity.position().getX(), entity.position().getY() - SIGN_OFFSET,
                        entity.position().getZ(), sign == HotelRules.Sign.TRADE ? config.npcTradeRgb() : config.npcQuestRgb()));
            }
        }
        npcs = found;
    }

    /** Laeuft vor dem Zeichnen jedes Items, die Farbe liegt also dahinter. */
    void renderSlot(ItemSlotBackgroundRenderEvent event) {
        if (slotColors.isEmpty() || event.location() != GuiItemLocation.CONTAINER) return;
        Integer rgb = slotColors.get(event.containerSlot());
        if (rgb == null) return;
        ScreenCanvas canvas = event.screenContext().canvas();
        int x = event.x(), y = event.y(), edge = 0xFF000000 | rgb;
        canvas.submitRelativeRect(x, y, SLOT, SLOT, 0x80000000 | rgb);
        canvas.submitRelativeRect(x - 1, y - 1, SLOT + 2, 1, edge);
        canvas.submitRelativeRect(x - 1, y + SLOT, SLOT + 2, 1, edge);
        canvas.submitRelativeRect(x - 1, y, 1, SLOT, edge);
        canvas.submitRelativeRect(x + SLOT, y, 1, SLOT, edge);
    }

    /** Hinweis ueber dem Slumber Inventory; (0, 0) ist die linke obere Ecke des Menues. */
    void renderMinionStatus(ContainerScreenRenderEvent event) {
        if (!inventoryOpen || !config.showMinionStatus().get() || event.layer() != ContainerScreenRenderEvent.Layer.SLOTS) return;
        boolean filled = addon.minionFilled();
        String text = HotelRules.minionStatus(filled);
        int rgb = filled ? config.npcCollectRgb() : 0xA0A0A0;
        float width = RenderableComponent.of(text).getWidth() + 12;
        float x = (event.view().width() - width) / 2f;
        float y = Math.max(-STATUS_HEIGHT - 3, -event.view().top()); // bleibt auch bei grosser GUI im Bild
        ScreenCanvas canvas = event.screenContext().canvas();
        canvas.submitRelativeRect(x - 1, y - 1, width + 2, STATUS_HEIGHT + 2, 0xFF000000 | rgb);
        canvas.submitRelativeRect(x, y, width, STATUS_HEIGHT, 0xFF14161F);
        canvas.submitText(text, x + 6, y + 3, 0xFF000000 | rgb, 1f, FontFlags.SHADOW);
    }
}
