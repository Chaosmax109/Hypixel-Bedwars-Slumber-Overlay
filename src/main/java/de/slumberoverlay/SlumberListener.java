package de.slumberoverlay;

import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.chat.ChatReceiveEvent;
import net.labymod.api.event.client.lifecycle.GameTickEvent;
import net.labymod.api.event.client.network.server.ServerJoinEvent;
import net.labymod.api.event.client.network.server.SubServerSwitchEvent;
import net.labymod.api.event.client.world.WorldLoadEvent;

public class SlumberListener {
    private static final int SCAN_INTERVAL_TICKS = 10;
    private final SlumberAddon addon;
    private int ticks;

    SlumberListener(SlumberAddon addon) { this.addon = addon; }

    @Subscribe
    public void onChat(ChatReceiveEvent event) {
        if (!addon.active()) return;
        // Originaltext, damit andere Addons die Zaehlung nicht beeinflussen
        String text = event.chatMessage().getOriginalPlainText();
        addon.games().onChat(text);
        if (addon.tracker().onChat(text)) addon.save();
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
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (event.phase() != Phase.POST || ++ticks % SCAN_INTERVAL_TICKS != 0 || !addon.active()) return;
        if (addon.labyAPI().minecraft().isIngame()) addon.readBalance();
        addon.updateGoals();
    }
}
