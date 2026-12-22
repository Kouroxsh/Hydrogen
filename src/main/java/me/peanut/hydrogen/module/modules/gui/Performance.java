package me.peanut.hydrogen.module.modules.gui;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventRender2D;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.ui.ingame.FrameTimes;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.WorldClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

@Info(name = "Performance", description = "Lightweight effects and recent frame statistics", category = Category.Gui)
public class Performance extends Module {

    private final Setting profile = new Setting("Profile", this, "Default", new ArrayList<>(Arrays.asList("Default", "Low FPS")));
    private final Setting frameStats = new Setting("Frame Stats", this, false);
    private final FrameTimes times = new FrameTimes(240);
    private WorldClient sampledWorld;
    private long previousFrame;
    private long nextRefresh;
    private String summary = "";

    public Performance() {
        addSetting(profile);
        addSetting(frameStats);
    }

    public boolean isLowFps() {
        return isEnabled() && "Low FPS".equalsIgnoreCase(profile.getMode());
    }

    public void onFrame() {
        if (!isEnabled() || !frameStats.isEnabled() || h2.panic || mc.theWorld == null || !mc.inGameHasFocus || mc.currentScreen != null) {
            if (previousFrame != 0) {
                resetSamples();
            }
            return;
        }
        if (sampledWorld != mc.theWorld) {
            resetSamples();
            sampledWorld = mc.theWorld;
        }

        long now = System.nanoTime();
        if (previousFrame != 0) {
            times.add(now - previousFrame);
        }
        previousFrame = now;
        if (times.size() >= 10 && now >= nextRefresh) {
            summary = String.format(Locale.ROOT, "%.0f FPS | %.1f ms avg | %.1f ms p95",
                    times.averageFps(), times.averageMs(), times.p95Ms());
            nextRefresh = now + 500_000_000;
        }
    }

    @EventTarget
    public void onRender(EventRender2D event) {
        if (!summary.isEmpty() && !h2.panic && !mc.gameSettings.showDebugInfo
                && !mc.gameSettings.hideGUI && mc.currentScreen == null) {
            int width = new ScaledResolution(mc).getScaledWidth();
            mc.fontRendererObj.drawStringWithShadow(summary,
                    (width - mc.fontRendererObj.getStringWidth(summary)) / 2.0F, 4, -1);
        }
    }

    @Override
    public void onDisable() {
        resetSamples();
        super.onDisable();
    }

    private void resetSamples() {
        times.clear();
        sampledWorld = null;
        previousFrame = 0;
        nextRefresh = 0;
        summary = "";
    }
}
