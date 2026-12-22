package me.peanut.hydrogen.ui.clickgui;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.file.files.ClickGuiConfig;
import me.peanut.hydrogen.font.FontHelper;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.module.modules.gui.ClickGUI;
import me.peanut.hydrogen.ui.clickgui.component.Frame;
import me.peanut.hydrogen.ui.clickgui.component.components.Button;
import me.peanut.hydrogen.utils.BlurUtil;
import me.peanut.hydrogen.utils.ParticleGenerator;
import me.peanut.hydrogen.utils.RenderUtil;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.StringUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ClickGui extends GuiScreen {

    public static final List<Frame> frames = new ArrayList<>();
    public static final int color = 0x99cfdcff;
    private static final int FILTER_TOP = 28;
    private static final int FILTER_HEIGHT = 14;
    private static final int GRID_TOP = 50;
    private static final int GAP = 7;

    private final List<Frame> visibleFrames = new ArrayList<>();
    private final Set<String> favorites = new LinkedHashSet<>();
    private boolean enabledOnly;
    private boolean favoritesOnly;
    private String keyNotice = "";
    private long noticeUntil;
    private GuiTextField search;
    private ParticleGenerator particles;
    private int particleWidth;
    private int particleHeight;
    private int scale;

    public ClickGui() {
        frames.clear();
        for (Category category : Category.values()) {
            frames.add(new Frame(category));
        }
    }

    @Override
    public void initGui() {
        String previousQuery = search == null ? "" : search.getText();
        boolean focused = search == null || search.isFocused();
        int searchWidth = Math.min(224, width - 16);
        search = new GuiTextField(0, fontRendererObj, (width - searchWidth) / 2, 8, searchWidth, 16);
        search.setMaxStringLength(64);
        search.setText(previousQuery);
        search.setFocused(focused);
        Keyboard.enableRepeatEvents(true);
        scale = new ScaledResolution(mc).getScaleFactor();
        updateResults(true);
    }

    private void updateResults(boolean resetScroll) {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        visibleFrames.clear();
        for (Frame frame : frames) {
            frame.filter(query, enabledOnly, favoritesOnly, favorites, resetScroll);
            if (frame.hasMatches()) {
                visibleFrames.add(frame);
            }
        }
        if (visibleFrames.isEmpty()) {
            return;
        }

        int columns = Math.min(visibleFrames.size(), Math.max(1, (width - 4 + GAP) / (Frame.WIDTH + GAP)));
        int rows = (visibleFrames.size() + columns - 1) / columns;
        int cellHeight = Math.max(13, (height - GRID_TOP - 18 - (rows - 1) * GAP) / rows);
        int left = (width - columns * Frame.WIDTH - (columns - 1) * GAP) / 2;
        for (int index = 0; index < visibleFrames.size(); index++) {
            visibleFrames.get(index).layout(left + index % columns * (Frame.WIDTH + GAP),
                    GRID_TOP + index / columns * (cellHeight + GAP), cellHeight);
        }
    }

    public Set<String> favoriteNames() {
        return Collections.unmodifiableSet(favorites);
    }

    public void loadFavorites(Collection<String> names) {
        favorites.clear();
        favorites.addAll(names);
    }

    public boolean isFavorite(Module module) {
        return favorites.contains(module.getName());
    }

    public void toggleFavorite(Module module) {
        String name = module.getName();
        if (!favorites.remove(name)) {
            favorites.add(name);
        }
    }

    public String keyConflict(Module edited, int key) {
        if (key == Keyboard.KEY_NONE) {
            return null;
        }
        for (Module module : Hydrogen.getClient().moduleManager.getModules()) {
            if (module != edited && module.getKeybind() == key) {
                return StringUtils.stripControlCodes(module.getName());
            }
        }
        for (KeyBinding binding : mc.gameSettings.keyBindings) {
            if (binding.getKeyCode() == key) {
                return I18n.format(binding.getKeyDescription());
            }
        }
        return null;
    }

    public void notifyKeyConflict(String key, String conflict) {
        keyNotice = key + " conflicts with " + conflict + ". Press again to bind.";
        noticeUntil = System.nanoTime() + 4_000_000_000L;
    }

    public void clearKeyNotice() {
        keyNotice = "";
    }

    @Override
    public void updateScreen() {
        search.updateCursorCounter();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Hydrogen client = Hydrogen.getClient();
        Module module = client.moduleManager.getModule(ClickGUI.class);
        drawRect(0, 0, width, height, 0x66101010);
        boolean lowFps = client.performance.isLowFps();
        if (!lowFps && client.settingsManager.getSettingByName(module, "Blur").isEnabled() && OpenGlHelper.isFramebufferEnabled()) {
            BlurUtil.blurAll(0.1F);
        }
        if (!lowFps && client.settingsManager.getSettingByName(module, "Particles").isEnabled()) {
            if (particles == null || particleWidth != width || particleHeight != height) {
                particleWidth = width;
                particleHeight = height;
                particles = new ParticleGenerator(100, width, height);
            }
            particles.drawParticles(0, 0, false);
        }

        search.drawTextBox();
        if (search.getText().isEmpty()) {
            int x = search.xPosition + (search.isFocused() ? 9 : 4);
            fontRendererObj.drawStringWithShadow("Search modules", x, search.yPosition + 4, 0xffaaaaaa);
        }
        drawFilter("Enabled Only", width / 2 - 86, width / 2 - 3, enabledOnly);
        drawFilter("Favorites", width / 2 + 3, width / 2 + 86, favoritesOnly);
        if (visibleFrames.isEmpty()) {
            drawCenteredString(fontRendererObj, "No matching modules", width / 2, GRID_TOP + 4, 0xffdddddd);
        }
        boolean ttf = client.settingsManager.getSettingByName(module, "Font Type").getMode().equalsIgnoreCase("TTF");
        int headerColor = new Color((int) client.settingsManager.getSettingByName(module, "Red").getValue(),
                (int) client.settingsManager.getSettingByName(module, "Green").getValue(),
                (int) client.settingsManager.getSettingByName(module, "Blue").getValue(),
                (int) client.settingsManager.getSettingByName(module, "Alpha").getValue()).getRGB();
        for (Frame frame : visibleFrames) {
            frame.renderFrame(scale, mouseX, mouseY, headerColor, ttf);
        }
        if (client.settingsManager.getSettingByName(module, "Tooltip").isEnabled()) {
            for (Frame frame : visibleFrames) {
                Button button = frame.hoveredButton(mouseX, mouseY);
                if (button != null) {
                    String text = button.mod.getDescription();
                    if (mouseX < frame.getX() + Button.FAVORITE_WIDTH) {
                        text = isFavorite(button.mod) ? "Remove from favorites" : "Add to favorites";
                    }
                    drawModuleTooltip(text, mouseX, mouseY, ttf);
                    break;
                }
            }
        }
        if (!keyNotice.isEmpty() && System.nanoTime() < noticeUntil) {
            drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(keyNotice, width - 12),
                    width / 2, height - 12, 0xffffb979);
        }
    }

    private void drawFilter(String label, int left, int right, boolean active) {
        drawRect(left, FILTER_TOP, right, FILTER_TOP + FILTER_HEIGHT, active ? 0x88546c86 : 0x88000000);
        drawCenteredString(fontRendererObj, label, (left + right) / 2, FILTER_TOP + 3, active ? 0xffffffff : 0xffbbbbbb);
    }

    private void drawModuleTooltip(String text, int mouseX, int mouseY, boolean ttf) {
        FontRenderer font = ttf ? FontHelper.sf_l : fontRendererObj;
        List<String> lines = font.listFormattedStringToWidth(text, width / 2);
        int textWidth = 0;
        for (String line : lines) {
            textWidth = Math.max(textWidth, font.getStringWidth(line));
        }
        int lineHeight = font.FONT_HEIGHT + 2;
        int textHeight = lines.size() * lineHeight;
        int x = Math.max(4, Math.min(mouseX + 10, width - textWidth - 5));
        int y = Math.max(4, Math.min(mouseY - textHeight - 4, height - textHeight - 5));
        RenderUtil.drawBorderedCorneredRect(x - 3, y - 3, x + textWidth + 3, y + textHeight + 1,
                2, 0x95000000, 0x80000000);
        for (String line : lines) {
            if (ttf) {
                FontHelper.sf_l.drawStringWithShadow(line, x, y, Color.WHITE);
            } else {
                font.drawStringWithShadow(line, x, y, -1);
            }
            y += lineHeight;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        search.mouseClicked(mouseX, mouseY, button);
        clearKeyNotice();
        if (button == 0 && mouseY >= FILTER_TOP && mouseY < FILTER_TOP + FILTER_HEIGHT) {
            int relativeX = mouseX - width / 2;
            if (relativeX >= -86 && relativeX < -3) {
                enabledOnly = !enabledOnly;
                updateResults(true);
                return;
            }
            if (relativeX >= 3 && relativeX < 86) {
                favoritesOnly = !favoritesOnly;
                updateResults(true);
                return;
            }
        }
        Frame clicked = null;
        for (Frame frame : visibleFrames) {
            if (!search.isFocused() && (frame.isWithinHeader(mouseX, mouseY) || frame.isWithinContent(mouseX, mouseY))) {
                clicked = frame;
            } else {
                frame.cancelInput();
            }
        }
        if (clicked != null) {
            Button row = clicked.hoveredButton(mouseX, mouseY);
            clicked.click(mouseX, mouseY, button);
            if (row != null && search != null && (enabledOnly || favoritesOnly)) {
                updateResults(false);
            }
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        for (Frame frame : visibleFrames) {
            frame.mouseReleased(mouseX, mouseY, button);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int x = Mouse.getEventX() * width / mc.displayWidth;
            int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            for (Frame frame : visibleFrames) {
                if (frame.isWithinContent(x, y)) {
                    frame.scrollBy(wheel > 0 ? -24 : 24);
                    break;
                }
            }
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            if (search.isFocused() && !search.getText().isEmpty()) {
                search.setText("");
                updateResults(true);
            } else {
                mc.displayGuiScreen(null);
            }
            return;
        }
        if (key == Keyboard.KEY_F && isCtrlKeyDown()) {
            visibleFrames.forEach(Frame::cancelInput);
            clearKeyNotice();
            search.setFocused(true);
            return;
        }
        if (search.isFocused()) {
            String previous = search.getText();
            search.textboxKeyTyped(character, key);
            if (!previous.equals(search.getText())) {
                updateResults(true);
            }
        } else {
            for (Frame frame : visibleFrames) {
                frame.keyTyped(character, key);
            }
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        visibleFrames.forEach(Frame::cancelInput);
        clearKeyNotice();
        search = null;
        if (!Hydrogen.getClient().panic) {
            new ClickGuiConfig().saveConfig();
        }
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
