package me.peanut.hydrogen.ui.ingame.components;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventRender2D;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.settings.Setting;

import me.peanut.hydrogen.ui.ingame.HudModuleList;

/**
 * Created by peanut on 18/02/2021
 */
@Info(name = "ArrayList", description = "Shows enabled modules", category = Category.Hud)
public class ArrayList extends Module {

    public final HudModuleList layout;

    public ArrayList() {
        java.util.ArrayList<String> array = new java.util.ArrayList<>();
        array.add("Rainbow");
        array.add("White");
        array.add("Category");
        java.util.ArrayList<String> sort = new java.util.ArrayList<>();
        sort.add("Length");
        sort.add("Alphabetical");

        addSetting(new Setting("Outline", this, true));
        addSetting(new Setting("Background", this, true));
        addSetting(new Setting("List Color",this, "Rainbow", array));
        Setting sorting = new Setting("Sorting", this, "Length", sort);
        Setting delay = new Setting("List Delay", this, 5, 0, 20, true);
        addSetting(sorting);
        addSetting(delay);
        layout = new HudModuleList(delay, sorting);
        addSetting(new Setting("Rb. Color Count", this, 100, 50, 1000, true));
        addSetting(new Setting("Rb. Saturation", this, 0.4, 0, 1, false));
        addSetting(new Setting("Rb. Delay", this, 4, 1, 10, true));
    }

    @EventTarget
    public void onRender(EventRender2D e) {
        if(Hydrogen.getClient().panic || Minecraft.getMinecraft().gameSettings.showDebugInfo) {
            return;
        }
        if (Hydrogen.getClient().moduleManager.getModulebyName("HUD").isEnabled()) {
            if (h2.performance.isLowFps()) {
                int width = new ScaledResolution(mc).getScaledWidth();
                int y = 4;
                for (Module module : layout.update(mc.fontRendererObj, true)) {
                    mc.fontRendererObj.drawStringWithShadow(module.getName(), width - layout.width(module) - 4, y, -1);
                    y += 11;
                }
            } else {
                h2.hud.style.drawArrayList();
            }
        }
    }
}
