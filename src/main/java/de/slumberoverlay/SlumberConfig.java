package de.slumberoverlay;

import net.labymod.api.addon.AddonConfig;
import net.labymod.api.client.gui.screen.widget.widgets.input.ButtonWidget.ButtonSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.SliderWidget.SliderSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.TextFieldWidget.TextFieldSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.color.ColorPickerWidget.ColorPickerSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.dropdown.DropdownWidget.DropdownSetting;
import net.labymod.api.configuration.loader.annotation.ConfigName;
import net.labymod.api.configuration.loader.property.ConfigProperty;
import net.labymod.api.configuration.settings.annotation.SettingSection;
import net.labymod.api.util.Color;
import net.labymod.api.util.MethodOrder;

@ConfigName("settings")
public class SlumberConfig extends AddonConfig {
    @SwitchSetting
    private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(true);

    @SettingSection("goals")
    @TextFieldSetting
    private final ConfigProperty<String> sessionGoal = new ConfigProperty<>("");

    @TextFieldSetting
    private final ConfigProperty<String> sessionTarget = new ConfigProperty<>("");

    @TextFieldSetting
    private final ConfigProperty<String> totalGoal = new ConfigProperty<>("");

    @SwitchSetting
    private final ConfigProperty<Boolean> goalNotification = new ConfigProperty<>(true);

    @SettingSection("ingame")
    @SwitchSetting
    private final ConfigProperty<Boolean> showLimit = new ConfigProperty<>(true);

    @SwitchSetting
    private final ConfigProperty<Boolean> limitColors = new ConfigProperty<>(true);

    @SliderSetting(min = 50, max = 99, steps = 1)
    private final ConfigProperty<Integer> warnPercent = new ConfigProperty<>(90);

    @ColorPickerSetting
    private final ConfigProperty<Color> warnColor = new ConfigProperty<>(Color.ofRGB(255, 140, 0));

    @ColorPickerSetting
    private final ConfigProperty<Color> fullColor = new ConfigProperty<>(Color.ofRGB(170, 0, 0));

    @SliderSetting(min = 1, max = History.MAX_DAYS, steps = 1)
    private final ConfigProperty<Integer> chartDays = new ConfigProperty<>(History.MAX_DAYS);

    @ColorPickerSetting
    private final ConfigProperty<Color> chartColor = new ConfigProperty<>(Color.ofRGB(127, 227, 154));

    @SettingSection("hotel")
    @SwitchSetting
    private final ConfigProperty<Boolean> markTradable = new ConfigProperty<>(true);

    @ColorPickerSetting
    private final ConfigProperty<Color> tradableColor = new ConfigProperty<>(Color.ofRGB(85, 255, 85));

    @SwitchSetting
    private final ConfigProperty<Boolean> markPurchasable = new ConfigProperty<>(true);

    @ColorPickerSetting
    private final ConfigProperty<Color> purchasableColor = new ConfigProperty<>(Color.ofRGB(255, 215, 94));

    @SwitchSetting
    private final ConfigProperty<Boolean> markNpcs = new ConfigProperty<>(true);

    @ColorPickerSetting
    private final ConfigProperty<Color> npcTradeColor = new ConfigProperty<>(Color.ofRGB(85, 255, 85));

    @ColorPickerSetting
    private final ConfigProperty<Color> npcQuestColor = new ConfigProperty<>(Color.ofRGB(255, 170, 0));

    @ColorPickerSetting
    private final ConfigProperty<Color> npcCollectColor = new ConfigProperty<>(Color.ofRGB(85, 255, 255));

    @SwitchSetting
    private final ConfigProperty<Boolean> showMinionStatus = new ConfigProperty<>(true);

    @SettingSection("obs")
    @ColorPickerSetting
    private final ConfigProperty<Color> obsBackground = new ConfigProperty<>(Color.ofRGB(18, 20, 38));

    @SliderSetting(min = 0, max = 100, steps = 5)
    private final ConfigProperty<Integer> obsTransparency = new ConfigProperty<>(20);

    @ColorPickerSetting
    private final ConfigProperty<Color> obsText = new ConfigProperty<>(Color.ofRGB(201, 203, 224));

    @ColorPickerSetting
    private final ConfigProperty<Color> obsNumber = new ConfigProperty<>(Color.ofRGB(255, 215, 94));

    @ColorPickerSetting
    private final ConfigProperty<Color> obsSession = new ConfigProperty<>(Color.ofRGB(127, 227, 154));

    @ColorPickerSetting
    private final ConfigProperty<Color> obsTotal = new ConfigProperty<>(Color.ofRGB(255, 215, 94));

    @SettingSection("alerts")
    @SwitchSetting
    private final ConfigProperty<Boolean> obsAlerts = new ConfigProperty<>(true);

    @SliderSetting(min = 0, max = 100, steps = 5)
    private final ConfigProperty<Integer> alertVolume = new ConfigProperty<>(50);

    @DropdownSetting
    private final ConfigProperty<AlertSound> sessionSound = ConfigProperty.createEnum(AlertSound.BELLS);

    @DropdownSetting
    private final ConfigProperty<AlertSound> totalSound = ConfigProperty.createEnum(AlertSound.BELLS);

    @MethodOrder(after = "enabled")
    @ButtonSetting
    public void syncBalance() { SlumberAddon.instance().syncFromMenu(); }

    @MethodOrder(after = "sessionTarget")
    @ButtonSetting
    public void calculateSessionGoal() { SlumberAddon.instance().calculateSessionGoalFromMenu(); }

    @MethodOrder(after = "goalNotification")
    @ButtonSetting
    public void resetSession() { SlumberAddon.instance().resetSessionFromMenu(); }

    @MethodOrder(after = "chartColor")
    @ButtonSetting
    public void openHistory() { SlumberAddon.instance().openHistory(); }

    @MethodOrder(after = "totalSound")
    @ButtonSetting
    public void openSoundFolder() { SlumberAddon.instance().openSoundFolder(); }

    @MethodOrder(after = "openSoundFolder")
    @ButtonSetting
    public void testSessionAlert() { SlumberAddon.instance().testAlert(true); }

    @MethodOrder(after = "testSessionAlert")
    @ButtonSetting
    public void testTotalAlert() { SlumberAddon.instance().testAlert(false); }

    @Override public ConfigProperty<Boolean> enabled() { return enabled; }
    public ConfigProperty<String> sessionGoal() { return sessionGoal; }
    public ConfigProperty<String> sessionTarget() { return sessionTarget; }
    public ConfigProperty<String> totalGoal() { return totalGoal; }
    public ConfigProperty<Boolean> goalNotification() { return goalNotification; }
    public ConfigProperty<Boolean> showLimit() { return showLimit; }
    public ConfigProperty<Boolean> obsAlerts() { return obsAlerts; }

    /** Farbe fuer die Ticket-Zahl im Spiel oder null fuer die normale Widget-Farbe. */
    public Integer limitColor(long total, long capacity) {
        if (!limitColors.get()) return null;
        return switch (LimitLevel.of(total, capacity, warnPercent.get())) {
            case NORMAL -> null;
            case WARNING -> rgb(warnColor);
            case FULL -> rgb(fullColor);
        };
    }

    public ConfigProperty<Integer> chartDays() { return chartDays; }
    public int chartRgb() { return rgb(chartColor); }
    public ConfigProperty<Boolean> markTradable() { return markTradable; }
    public ConfigProperty<Boolean> markPurchasable() { return markPurchasable; }
    public ConfigProperty<Boolean> markNpcs() { return markNpcs; }
    public ConfigProperty<Boolean> showMinionStatus() { return showMinionStatus; }
    public int tradableRgb() { return rgb(tradableColor); }
    public int purchasableRgb() { return rgb(purchasableColor); }
    public int npcTradeRgb() { return rgb(npcTradeColor); }
    public int npcQuestRgb() { return rgb(npcQuestColor); }
    public int npcCollectRgb() { return rgb(npcCollectColor); }

    public AlertSettings alertSettings() {
        return new AlertSettings(alertVolume.get(), sessionSound.get(), totalSound.get());
    }

    public OverlayStyle overlayStyle() {
        return new OverlayStyle(rgb(obsBackground), obsTransparency.get(), rgb(obsText), rgb(obsNumber),
                rgb(obsSession), rgb(obsTotal));
    }

    private static int rgb(ConfigProperty<Color> property) {
        Color c = property.get();
        return c.getRed() << 16 | c.getGreen() << 8 | c.getBlue();
    }
}
