package me.peanut.hydrogen.ui.ingame;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.ui.ingame.style.Style;
import me.peanut.hydrogen.ui.ingame.style.styles.Classic;
import me.peanut.hydrogen.ui.ingame.style.styles.New;
import me.peanut.hydrogen.ui.ingame.style.styles.Tephra;

import java.util.ArrayList;
import java.util.Arrays;

@Info(name = "HUD", description = "The overlay", category = Category.Gui)
public class HUD extends Module {

    private final Setting selectedStyle = new Setting("Style", this, "New", new ArrayList<>(Arrays.asList("Classic", "New", "Tephra")));
    private String appliedStyle;
    public Style style = new New();

    public HUD() {
        addSetting(new Setting("Time Format", this, "24H", new ArrayList<>(Arrays.asList("24H", "12H"))));
        addSetting(selectedStyle);
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        String mode = selectedStyle.getMode();
        if (mode.equals(appliedStyle)) {
            return;
        }
        boolean applyDefaults = h2.firstStart || appliedStyle != null;
        switch (mode) {
            case "Classic":
                if (applyDefaults) Classic.loadSettings();
                style = new Classic();
                break;
            case "Tephra":
                if (applyDefaults) Tephra.loadSettings();
                style = new Tephra();
                break;
            default:
                if (applyDefaults) New.loadSettings();
                style = new New();
                break;
        }
        appliedStyle = mode;
    }
}
