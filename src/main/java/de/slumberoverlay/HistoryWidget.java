package de.slumberoverlay;

import java.time.LocalDate;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.labymod.api.client.gfx.pipeline.renderer.text.FontFlags;
import net.labymod.api.client.gui.hud.binding.category.HudWidgetCategory;
import net.labymod.api.client.gui.hud.hudwidget.HudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.SimpleHudWidget;
import net.labymod.api.client.gui.hud.position.HudSize;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.gui.screen.ScreenContext;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.render.font.RenderableComponent;

/** Balkendiagramm der letzten Tage, Anzahl einstellbar. */
public class HistoryWidget extends SimpleHudWidget<HudWidgetConfig> {
    private static final int MIN_WIDTH = 92, DAY_WIDTH = 24, MAX_BAR = 34, HEIGHT = 84, PAD = 4, BASE = HEIGHT - 13, BAR_SPACE = 38;
    private static final float SMALL = 0.7f;
    private final History history;
    private final IntSupplier color, count;
    private final BooleanSupplier visible;

    HistoryWidget(History history, Icon icon, IntSupplier color, IntSupplier count, BooleanSupplier visible) {
        super("slumberhistory", HudWidgetConfig.class);
        this.history = history;
        this.color = color;
        this.count = count;
        this.visible = visible;
        this.icon = icon;
        bindCategory(HudWidgetCategory.INGAME);
    }

    @Override public void render(RenderPhase phase, ScreenContext context, boolean editor, HudSize size) {
        List<History.Day> days = history.lastDays(LocalDate.now(), count.getAsInt());
        int width = Math.max(MIN_WIDTH, 2 * PAD + days.size() * DAY_WIDTH);
        size.set(width, HEIGHT);
        if (!phase.canRender()) return;
        ScreenCanvas canvas = context.canvas();
        long sum = days.stream().mapToLong(History.Day::earned).sum();
        long max = Math.max(1, days.stream().mapToLong(History.Day::earned).max().orElse(1));
        canvas.submitRelativeRect(0, 0, width, HEIGHT, 0x90000000);
        canvas.submitText(History.title(days.size()) + ": +" + Goals.format(sum), PAD, PAD, 0xFFFFFFFF, 1f, FontFlags.SHADOW);
        float step = (width - 2f * PAD) / days.size(), bar = Math.min(MAX_BAR, step - 6);
        for (int i = 0; i < days.size(); i++) {
            History.Day day = days.get(i);
            float middle = PAD + (i + 0.5f) * step;
            float height = day.earned() == 0 ? 1 : Math.max(2, (float) BAR_SPACE * day.earned() / max);
            boolean today = i == days.size() - 1;
            canvas.submitRelativeRect(middle - bar / 2, BASE - height, bar, height, (today ? 0xFF000000 : 0xB0000000) | color.getAsInt());
            centered(canvas, Goals.format(day.earned()), middle, BASE - height - 8, 0xFFFFFFFF);
            centered(canvas, day.label(), middle, BASE + 3, today ? 0xFFFFFFFF : 0xFFB0B0B0);
        }
    }

    private static void centered(ScreenCanvas canvas, String text, float middle, float y, int argb) {
        float width = RenderableComponent.of(text).getWidth() * SMALL;
        canvas.submitText(text, middle - width / 2, y, argb, SMALL, FontFlags.SHADOW);
    }

    @Override public boolean isVisibleInGame() { return visible.getAsBoolean(); }
}
