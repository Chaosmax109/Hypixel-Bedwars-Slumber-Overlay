package de.slumberoverlay;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.labymod.api.client.gui.hud.binding.category.HudWidgetCategory;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidget;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.text.TextLine;
import net.labymod.api.client.gui.icon.Icon;

/** Ein einzelner Wert als eigenes Widget, damit jeder Punkt fuer sich verschoben und abgeschaltet werden kann. */
public class SlumberHudWidget extends TextHudWidget<TextHudWidgetConfig> {
    private final String label;
    private final Supplier<Object> value;
    private final BooleanSupplier visible;
    private TextLine line;

    SlumberHudWidget(String id, String label, Icon icon, Supplier<Object> value, BooleanSupplier visible) {
        super(id);
        this.label = label;
        this.value = value;
        this.visible = visible;
        this.icon = icon;
        bindCategory(HudWidgetCategory.INGAME);
    }

    @Override public void load(TextHudWidgetConfig config) {
        super.load(config);
        line = createLine(label, value.get());
    }

    @Override public void onTick(boolean isEditorContext) {
        if (line != null) line.updateAndFlush(value.get());
    }

    @Override public boolean isVisibleInGame() { return visible.getAsBoolean(); }
}
