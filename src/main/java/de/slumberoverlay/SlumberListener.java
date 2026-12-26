package de.slumberoverlay;

import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.chat.ChatReceiveEvent;
import net.labymod.api.event.client.lifecycle.GameTickEvent;
import net.labymod.api.event.client.network.server.ServerJoinEvent;
import net.labymod.api.event.client.network.server.SubServerSwitchEvent;
import net.labymod.api.event.client.render.item.ItemSlotBackgroundRenderEvent;
import net.labymod.api.event.client.world.WorldLoadEvent;

public class SlumberListener {
    private static final int SCAN_INTERVAL_TICKS = 10, MENU_INTERVAL_TICKS = 2;
    private final SlumberAddon addon;
    private int ticks;

    SlumberListener(SlumberAddon addon) { this.addon = addon; }

    @Subscribe
    public void onChat(ChatReceiveEvent event) {
        if (!addon.active()) return;
        // Originaltext, damit andere Addons die Zaehlung nicht beeinflussen
        addon.onChat(event.chatMessage().getOriginalPlainText());
    }

    @Subscribe
    public void onWorldLoad(WorldLoadEvent event) { worldChanged(); }

    @Subscribe
    public void onServerJoin(ServerJoinEvent event) { worldChanged(); }

    @Subscribe
    public void onLobbySwitch(SubServerSwitchEvent event) { worldChanged(); }

    private void worldChanged() {
        addon.tracker().forgetObservation();
        addon.games().onWorldChange();
        addon.markers().clear();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (event.phase() != Phase.POST || !addon.active()) return;
        ticks++;
        if (ticks % MENU_INTERVAL_TICKS == 0) addon.markers().scanMenu();
        if (ticks % SCAN_INTERVAL_TICKS != 0) return;
        addon.markers().scanNpcs();
        if (!addon.markers().npcs().isEmpty()) addon.registerGlow();
        if (addon.labyAPI().minecraft().isIngame()) addon.readBalance();
        addon.updateGoals();
        addon.recordTick();
    }

    @Subscribe
    public void onSlotBackground(ItemSlotBackgroundRenderEvent event) {
        if (addon.active()) addon.markers().renderSlot(event);
    }
}
