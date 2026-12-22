package me.peanut.hydrogen.ui.ingame;

import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.font.H2FontRenderer;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import net.minecraft.client.gui.FontRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class HudModuleList {

    private final Setting delay;
    private final Setting sorting;
    private final List<Module> visible = new ArrayList<>();
    private final List<Module> previous = new ArrayList<>();
    private final List<Module> ordered = new ArrayList<>();
    private final Map<Module, Integer> widths = new IdentityHashMap<>();
    private FontRenderer font;
    private boolean unicode;
    private boolean lengthSort;
    private long animationTime;
    private long nextWidthRefresh;

    public HudModuleList(Setting delay, Setting sorting) {
        this.delay = delay;
        this.sorting = sorting;
    }

    public List<Module> update(FontRenderer activeFont, boolean immediate) {
        boolean customFont = activeFont instanceof H2FontRenderer;
        long now = System.nanoTime();
        boolean fontChanged = font != activeFont || unicode != activeFont.getUnicodeFlag();
        boolean refreshWidths = fontChanged || now >= nextWidthRefresh;
        if (refreshWidths) {
            font = activeFont;
            unicode = activeFont.getUnicodeFlag();
            widths.clear();
            nextWidthRefresh = now + 1_000_000_000L;
        }

        long interval = (long) delay.getValue() * 1_000_000;
        int step;
        if (immediate || interval <= 0 || fontChanged || now - animationTime >= 250_000_000) {
            step = Integer.MAX_VALUE;
            animationTime = now;
        } else {
            step = (int) ((now - animationTime) / interval);
            animationTime += step * interval;
        }

        visible.clear();
        for (Module module : Hydrogen.getClient().moduleManager.getModules()) {
            int slide = customFont ? module.getSlideTTF() : module.getSlideMC();
            boolean enabled = module.isVisible() && module.isEnabled();
            if (enabled || slide != 0 || fontChanged) {
                int target = enabled ? width(module) : 0;
                int next = slide < target ? slide + Math.min(step, target - slide) : slide - Math.min(step, slide - target);
                module.setSlideTTF(customFont ? next : 0);
                module.setSlideMC(customFont ? 0 : next);
                if (module.isVisible() && (enabled || next > 0)) {
                    visible.add(module);
                }
            }
        }

        boolean sortByWidth = "Length".equalsIgnoreCase(sorting.getMode());
        if (refreshWidths || lengthSort != sortByWidth || !visible.equals(previous)) {
            lengthSort = sortByWidth;
            previous.clear();
            previous.addAll(visible);
            ordered.clear();
            ordered.addAll(visible);
            ordered.sort(lengthSort ? Comparator.comparingInt(this::width).reversed() : Comparator.comparing(Module::getName));
        }
        return ordered;
    }

    public int width(Module module) {
        Integer cached = widths.get(module);
        if (cached != null) {
            return cached;
        }
        int measured = font.getStringWidth(module.getName());
        widths.put(module, measured);
        return measured;
    }
}
